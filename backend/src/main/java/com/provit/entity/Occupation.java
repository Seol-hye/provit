package com.provit.entity;

import org.hibernate.annotations.DynamicInsert;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** 직군 */
@Entity
@Table(name = "T_OCCUPATION")
@DynamicInsert
@Getter
@Setter
public class Occupation {

    @Id
    private String occupationCode;

    private String occupationName;
}
