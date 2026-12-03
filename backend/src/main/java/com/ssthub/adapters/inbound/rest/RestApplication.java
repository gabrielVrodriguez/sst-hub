package com.ssthub.adapters.inbound.rest;

import javax.ws.rs.ApplicationPath;
import javax.ws.rs.core.Application;

/**
 * Activates JAX-RS under {@code /sst-hub-backend/api}. Resources are discovered automatically.
 */
@ApplicationPath("/api")
public class RestApplication extends Application {
}
