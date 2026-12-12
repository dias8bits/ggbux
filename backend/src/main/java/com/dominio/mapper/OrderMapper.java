package com.dominio.mapper;

import com.dominio.domain.order.Order;
import com.dominio.dto.response.AdminOrderGetResponse;
import com.dominio.dto.response.CheckoutPostResponse;
import com.dominio.dto.response.OrderGetResponse;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface OrderMapper {

    CheckoutPostResponse toCheckoutPostResponse(Order order);

    OrderGetResponse toOrderGetResponse(Order order);

    AdminOrderGetResponse toAdminOrderGetResponse(Order order);
}
