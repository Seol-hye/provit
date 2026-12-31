package com.provit.entity;

import java.util.Date;

import org.hibernate.annotations.DynamicInsert;

import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** 이력서 학력 */
@Entity
@Table(name = "T_EDUCATION")
@DynamicInsert
@Getter
@Setter
public class Education {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "SEQ_T_EDUCATION")
    @SequenceGenerator(name = "SEQ_T_EDUCATION", sequenceName = "SEQ_T_EDUCATION", allocationSize = 1)
    private Integer eduNum;

    private Integer resumeNum;

    private String schoolName;

    @Convert(converter = DateOnlyConverter.class)
    private Date admissionDate;

    @Convert(converter = DateOnlyConverter.class)
    private Date graduationDate;

    private String major;

    private String educationStatus;
}
