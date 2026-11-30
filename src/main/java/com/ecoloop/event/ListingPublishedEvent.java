package com.ecoloop.event;

import com.ecoloop.entity.Listing;

/** Published when a seller activates/publishes a listing. */
public record ListingPublishedEvent(Listing listing) {
}
