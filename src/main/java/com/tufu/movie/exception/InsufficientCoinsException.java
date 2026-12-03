package com.tufu.movie.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

/** 402 with {@code price}, {@code balance} and {@code shortfall} so apps can offer the right top-up. */
public class InsufficientCoinsException extends ErrorResponseException {

    public InsufficientCoinsException(long price, long balance) {
        super(HttpStatus.PAYMENT_REQUIRED, problem(price, balance), null);
    }

    private static ProblemDetail problem(long price, long balance) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.PAYMENT_REQUIRED, "Not enough coins");
        detail.setProperty("code", "INSUFFICIENT_COINS");
        detail.setProperty("price", price);
        detail.setProperty("balance", balance);
        detail.setProperty("shortfall", Math.max(0, price - balance));
        return detail;
    }
}
