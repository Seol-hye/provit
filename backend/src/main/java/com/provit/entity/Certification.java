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

/** 이력서 자격증 */
@Entity
@Table(name = "T_CERTIFICATION")
@DynamicInsert
@Getter
@Setter
public class Certification {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "SEQ_T_CERTIFICATION")
    @SequenceGenerator(name = "SEQ_T_CERTIFICATION", sequenceName = "SEQ_T_CERTIFICATION", allocationSize = 1)
    private Integer certNum;

    private Integer resumeNum;

    private String certName;

    private String certGrade;

    @Convert(converter = DateOnlyConverter.class)
    private Date issueDate;
}
