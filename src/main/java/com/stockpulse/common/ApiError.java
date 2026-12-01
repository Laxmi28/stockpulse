package com.stockpulse.common;

import java.time.Instant;

/** Consistent JSON error body returned by the REST API. */
public record ApiError(Instant timestamp, int status, String message, String path) {
}