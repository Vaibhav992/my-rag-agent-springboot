package com.airesearch.mapper;

import com.airesearch.config.MapStructConfig;
import com.airesearch.dto.PurchaseResponse;
import com.airesearch.entity.CreditPurchase;
import org.mapstruct.Mapper;

@Mapper(config = MapStructConfig.class)
public interface PurchaseMapper {

    PurchaseResponse toResponse(CreditPurchase purchase);
}
