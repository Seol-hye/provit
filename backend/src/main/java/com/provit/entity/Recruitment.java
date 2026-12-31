package com.provit.entity;

import java.util.Date;

import org.hibernate.annotations.DynamicInsert;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import lombok.Getter;
import lombok.Setter;

/** 채용 공고 */
@Entity
@Table(name = "T_RECRUITMENT")
@DynamicInsert
@Getter
@Setter
public class Recruitment {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "SEQ_T_RECRUITMENT")
    @SequenceGenerator(name = "SEQ_T_RECRUITMENT", sequenceName = "SEQ_T_RECRUITMENT", allocationSize = 1)
    private Long recruitmentNum;

    private String saraminJobId;

    private String companyName;

    private String title;

    private String jobUrl;

    private String locationName;

    private String jobName;

    private String experienceLevel;

    @Temporal(TemporalType.TIMESTAMP)
    private Date expirationDate;

    private String closeType;

    private Integer isActive;

    @Temporal(TemporalType.TIMESTAMP)
    private Date createdAt;
}
