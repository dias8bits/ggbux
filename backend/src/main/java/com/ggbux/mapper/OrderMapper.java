package com.ggbux.mapper;

import com.ggbux.domain.order.Order;
import com.ggbux.dto.response.AdminOrderGetResponse;
import com.ggbux.dto.response.CheckoutPostResponse;
import com.ggbux.dto.response.OrderGetResponse;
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
