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

/** 이력서 경력 */
@Entity
@Table(name = "T_CAREER")
@DynamicInsert
@Getter
@Setter
public class Career {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "SEQ_T_CAREER")
    @SequenceGenerator(name = "SEQ_T_CAREER", sequenceName = "SEQ_T_CAREER", allocationSize = 1)
    private Integer careerNum;

    private Integer resumeNum;

    private String companyName;

    @Convert(converter = DateOnlyConverter.class)
    private Date joinDate;

    @Convert(converter = DateOnlyConverter.class)
    private Date resignDate;

    private String mainDuty;
}
