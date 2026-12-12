package com.dominio.mapper;

import com.dominio.domain.order.Order;
import com.dominio.dto.response.AdminOrderGetResponse;
import com.dominio.dto.response.CheckoutPostResponse;
import com.dominio.dto.response.OrderGetResponse;
import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface OrderMapper {

    CheckoutPostResponse toCheckoutPostResponse(Order order);

    OrderGetResponse toOrderGetResponse(Order order);

    @Mapping(target = "orderUrl", expression = "java(storeOrigin + \"/pedido/\" + order.getId())")
    AdminOrderGetResponse toAdminOrderGetResponse(Order order, @Context String storeOrigin);
}
