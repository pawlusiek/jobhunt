/**
 * Module: offers - importing job offers from external portals, deduplication, search.
 * <p>
 * Planned structure (same as profile): domain, application/port/in, application/port/out,
 * adapter/in/web, adapter/out/persistence, adapter/out/portal (one adapter per portal behind OfferSource port).
 * <p>
 * Status: not started. First candidate for extraction into a separate service (strangler, week 6).
 */
package dev.jobhunt.offers;
