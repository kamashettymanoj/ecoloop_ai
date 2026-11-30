package com.ecoloop.dto;

import com.ecoloop.entity.User;

/** Minimal seller information shown next to listings. */
public record SellerSummary(Long id, String name, String companyName, String location) {
    public static SellerSummary from(User u) {
        return new SellerSummary(u.getId(), u.getName(), u.getCompanyName(), u.getLocation());
    }
}
