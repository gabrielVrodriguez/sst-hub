package com.ssthub.adapters.inbound.rest;

import javax.ws.rs.ApplicationPath;
import javax.ws.rs.core.Application;

/**
 * Activates JAX-RS under {@code /sst-hub-backend/api}. Resources are discovered automatically.
 */
@ApplicationPath("/api")
public class RestApplication extends Application {

    /** JSON with an explicit charset, so clients never depend on the server's platform encoding. */
    public static final String JSON_UTF8 = "application/json;charset=UTF-8";
}
