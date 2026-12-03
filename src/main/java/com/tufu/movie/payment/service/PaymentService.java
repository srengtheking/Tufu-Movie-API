package com.tufu.movie.payment.service;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.tufu.movie.client.repository.ClientRepository;
import com.tufu.movie.common.PageResponse;
import com.tufu.movie.common.Pages;
import com.tufu.movie.exception.BadRequestException;
import com.tufu.movie.exception.ResourceNotFoundException;
import com.tufu.movie.payment.dto.PaymentRequest;
import com.tufu.movie.payment.dto.PaymentResponse;
import com.tufu.movie.payment.dto.PaymentWebhookEvent;
import com.tufu.movie.payment.entity.Payment;
import com.tufu.movie.payment.repository.PaymentRepository;
import com.tufu.movie.wallet.entity.CoinPackage;
import com.tufu.movie.wallet.entity.WalletTransaction;
import com.tufu.movie.wallet.repository.CoinPackageRepository;
import com.tufu.movie.wallet.service.WalletService;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Checkout flow:
 * <ol>
 * <li>The app creates a PENDING payment for a coin pack and hands the
 * {@code reference}
 * to the payment provider's checkout (ABA PayWay, a card processor, KHQR,
 * ...).</li>
 * <li>The provider calls {@code /payments/webhook}. The signature is verified,
 * the amount
 * checked against our record, and coins are credited exactly once.</li>
 * </ol>
 * With {@code app.payment.sandbox-enabled}, the app can complete step 2 itself
 * through
 * {@code /payments/{id}/sandbox/complete}, for development without a provider
 * account.
 */
@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepository paymentRepository;
    private final CoinPackageRepository coinPackageRepository;
    private final ClientRepository clientRepository;
    private final WalletService walletService;
    private final JsonMapper jsonMapper;
    private final String webhookSecret;
    private final boolean sandboxEnabled;

    public PaymentService(
            PaymentRepository paymentRepository,
            CoinPackageRepository coinPackageRepository,
            ClientRepository clientRepository,
            WalletService walletService,
            JsonMapper jsonMapper,
            @Value("${app.payment.webhook-secret:}") String webhookSecret,
            @Value("${app.payment.sandbox-enabled:false}") boolean sandboxEnabled) {
        this.paymentRepository = paymentRepository;
        this.coinPackageRepository = coinPackageRepository;
        this.clientRepository = clientRepository;
        this.walletService = walletService;
        this.jsonMapper = jsonMapper;
        this.webhookSecret = webhookSecret == null ? "" : webhookSecret;
        this.sandboxEnabled = sandboxEnabled;
        if (sandboxEnabled) {
            log.warn("Payment sandbox is ENABLED: clients can complete payments without a provider. "
                    + "Set PAYMENT_SANDBOX_ENABLED=false in production.");
        }
    }

    @Transactional
    public PaymentResponse create(Long clientId, PaymentRequest request) {
        CoinPackage pack = coinPackageRepository.findById(request.packageId())
                .filter(CoinPackage::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Coin package"));

        Payment payment = new Payment();
        payment.setReference("TUFU-" + UUID.randomUUID().toString().replace("-", "").substring(0, 20).toUpperCase());
        payment.setClient(clientRepository.getReferenceById(clientId));
        payment.setCoinPackage(pack);
        payment.setCoins(pack.totalCoins());
        payment.setAmountCents(pack.getPriceCents());
        payment.setCurrency(pack.getCurrency());
        payment.setMethod(request.method());
        return PaymentResponse.of(paymentRepository.save(payment), sandboxEnabled, null);
    }

    @Transactional(readOnly = true)
    public PaymentResponse get(Long clientId, Long paymentId) {
        return PaymentResponse.of(owned(clientId, paymentId), sandboxEnabled, null);
    }

    @Transactional(readOnly = true)
    public PageResponse<PaymentResponse> list(Long clientId, int page, int size) {
        return PageResponse.of(
                paymentRepository.findByClient_IdOrderByCreatedAtDesc(clientId, Pages.of(page, size, Sort.unsorted())),
                p -> PaymentResponse.of(p, sandboxEnabled, null));
    }

    @Transactional
    public PaymentResponse cancel(Long clientId, Long paymentId) {
        Payment payment = owned(clientId, paymentId);
        if (payment.getStatus() != Payment.Status.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only pending payments can be cancelled");
        }
        payment.setStatus(Payment.Status.CANCELLED);
        return PaymentResponse.of(payment, sandboxEnabled, null);
    }

    /**
     * Development only: simulates the provider confirming (or declining) the
     * payment.
     */
    @Transactional
    public PaymentResponse sandboxComplete(Long clientId, Long paymentId, boolean success) {
        if (!sandboxEnabled) {
            throw new ResourceNotFoundException("Endpoint");
        }
        Payment owned = owned(clientId, paymentId);
        Payment payment = success
                ? markPaid(owned.getReference(), "SANDBOX-" + owned.getReference())
                : markFailed(owned.getReference(), "Declined in sandbox");
        long balance = clientRepository.findById(clientId).map(c -> c.getCoinBalance()).orElse(0L);
        return PaymentResponse.of(payment, true, balance);
    }

    /**
     * Verifies the signature over the raw body, then applies the event. Safe to
     * call
     * repeatedly with the same event (providers retry deliveries).
     */
    @Transactional
    public void handleWebhook(byte[] rawBody, String signatureHeader) {
        if (webhookSecret.isBlank()) {
            log.error("Payment webhook received but PAYMENT_WEBHOOK_SECRET is not set");
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Webhook not configured");
        }
        if (!validSignature(rawBody, signatureHeader)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid signature");
        }
        PaymentWebhookEvent event;
        try {
            event = jsonMapper.readValue(rawBody, PaymentWebhookEvent.class);
        } catch (JacksonException e) {
            throw new BadRequestException("Malformed webhook body");
        }
        if (event.reference() == null || event.status() == null) {
            throw new BadRequestException("reference and status are required");
        }

        Payment payment = paymentRepository.findByReferenceForUpdate(event.reference())
                .orElseThrow(() -> new ResourceNotFoundException("Payment"));
        if (event.amountCents() != null && event.amountCents() != payment.getAmountCents()
                || event.currency() != null && !event.currency().equalsIgnoreCase(payment.getCurrency())) {
            log.error("Webhook amount mismatch for {}: got {} {}, expected {} {}", payment.getReference(),
                    event.amountCents(), event.currency(), payment.getAmountCents(), payment.getCurrency());
            throw new BadRequestException("Amount does not match the payment");
        }

        switch (event.status().toUpperCase()) {
            case "PAID", "SUCCESS", "COMPLETED" -> markPaid(event.reference(), event.transactionId());
            case "FAILED", "DECLINED", "CANCELLED" -> markFailed(event.reference(),
                    event.failureReason() == null ? "Payment was not completed" : event.failureReason());
            default -> log.info("Ignoring webhook status {} for {}", event.status(), event.reference());
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<PaymentResponse> adminSearch(Payment.Status status, int page, int size) {
        return PageResponse.of(
                paymentRepository.search(status, Pages.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))),
                PaymentResponse::forAdmin);
    }

    /** Credits coins once. Already-paid payments are returned unchanged. */
    private Payment markPaid(String reference, String providerTransactionId) {
        Payment payment = paymentRepository.findByReferenceForUpdate(reference)
                .orElseThrow(() -> new ResourceNotFoundException("Payment"));
        if (payment.getStatus() == Payment.Status.PAID) {
            return payment;
        }
        if (payment.getStatus() == Payment.Status.CANCELLED) {
            // Money arrived for a payment the client abandoned: still honour it.
            log.warn("Payment {} was cancelled but the provider reports it paid; crediting coins", reference);
        }
        payment.setStatus(Payment.Status.PAID);
        payment.setPaidAt(Instant.now());
        payment.setProviderTransactionId(providerTransactionId);
        payment.setFailureReason(null);
        walletService.apply(payment.getClient().getId(), payment.getCoins(), WalletTransaction.Type.TOP_UP,
                "Top up · " + payment.getCoinPackage().getName(), payment.getId(), null);
        return payment;
    }

    private Payment markFailed(String reference, String reason) {
        Payment payment = paymentRepository.findByReferenceForUpdate(reference)
                .orElseThrow(() -> new ResourceNotFoundException("Payment"));
        if (payment.getStatus() == Payment.Status.PENDING) {
            payment.setStatus(Payment.Status.FAILED);
            payment.setFailureReason(reason.length() > 255 ? reason.substring(0, 255) : reason);
        }
        return payment;
    }

    private Payment owned(Long clientId, Long paymentId) {
        return paymentRepository.findByIdAndClient_Id(paymentId, clientId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment"));
    }

    private boolean validSignature(byte[] body, String header) {
        if (header == null) {
            return false;
        }
        String provided = header.startsWith("sha256=") ? header.substring(7) : header;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String expected = HexFormat.of().formatHex(mac.doFinal(body));
            return MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII),
                    provided.toLowerCase().getBytes(StandardCharsets.US_ASCII));
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new IllegalStateException(e);
        }
    }

    public boolean isSandboxEnabled() {
        return sandboxEnabled;
    }
}
