package com.tufu.movie.common;

/**
 * What the signed-in client has done with a title. Null in responses for anonymous callers.
 *
 * @param owned           free, or bought by this client
 * @param favoriteId      id of the favorite entry, for removing it; null when not a favorite
 * @param progressSeconds saved playback position; null when never played
 */
public record ViewerState(boolean owned, Long favoriteId, Integer progressSeconds) {
}
