package com.airesearch.mapper;

import com.airesearch.config.MapStructConfig;
import com.airesearch.dto.LedgerEntryResponse;
import com.airesearch.entity.CreditLedgerEntry;
import org.mapstruct.Mapper;

@Mapper(config = MapStructConfig.class)
public interface CreditMapper {

    LedgerEntryResponse toResponse(CreditLedgerEntry entry);
}
