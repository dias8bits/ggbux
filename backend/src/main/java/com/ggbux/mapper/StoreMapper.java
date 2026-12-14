package com.ggbux.mapper;

import com.ggbux.domain.store.StoreSettings;
import com.ggbux.dto.request.SettingsPutRequest;
import com.ggbux.dto.response.SettingsGetResponse;
import com.ggbux.dto.response.StoreGetResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface StoreMapper {

    StoreGetResponse toStoreGetResponse(StoreSettings settings);

    SettingsGetResponse toSettingsGetResponse(StoreSettings settings);

    @Mapping(target = "id", ignore = true)
    void update(SettingsPutRequest request, @MappingTarget StoreSettings settings);
}
