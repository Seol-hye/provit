package com.provit.entity;

import org.hibernate.annotations.DynamicInsert;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** 게시판 분류 */
@Entity
@Table(name = "T_CATEGORY")
@DynamicInsert
@Getter
@Setter
public class Category {

    @Id
    private Integer categoryNum;

    private String categoryName;
}
