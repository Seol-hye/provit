package com.provit.entity;

import java.util.Date;

import org.hibernate.annotations.DynamicInsert;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import lombok.Getter;
import lombok.Setter;

/** 로그인 유지용 토큰 */
@Entity
@Table(name = "T_REFRESH_TOKEN")
@DynamicInsert
@Getter
@Setter
public class RefreshToken {

    @Id
    private String tokenId;

    private Long userNum;

    @Temporal(TemporalType.TIMESTAMP)
    private Date expiresAt;
}
