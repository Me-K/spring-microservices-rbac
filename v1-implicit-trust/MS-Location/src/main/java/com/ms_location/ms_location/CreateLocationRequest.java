package com.ms_location.ms_location;

import java.math.BigDecimal;

public record CreateLocationRequest(
        BigDecimal latitude,
        BigDecimal longitude,
        BigDecimal altitude,
        Integer userId
) {}
