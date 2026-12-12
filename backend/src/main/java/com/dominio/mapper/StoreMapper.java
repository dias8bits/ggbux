package com.dominio.mapper;

import com.dominio.domain.store.StoreSettings;
import com.dominio.dto.request.SettingsPutRequest;
import com.dominio.dto.response.SettingsGetResponse;
import com.dominio.dto.response.StoreGetResponse;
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
