package com.provit.entity;

import java.util.Date;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** 생년월일, 입학일처럼 시각이 필요 없는 날짜는 시각을 버리고 저장한다. */
@Converter
public class DateOnlyConverter implements AttributeConverter<Date, java.sql.Date> {

    @Override
    public java.sql.Date convertToDatabaseColumn(Date date) {
        return date == null ? null : new java.sql.Date(date.getTime());
    }

    @Override
    public Date convertToEntityAttribute(java.sql.Date date) {
        return date == null ? null : new Date(date.getTime());
    }
}
