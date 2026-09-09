package com.mall.station.dto;

import java.math.BigDecimal;

public class LeaderScoreDTO {
    private Long leaderId;
    private String leaderNo;
    private String leaderName;
    private Long stationId;
    private String stationName;
    private Long cityId;
    private Long totalOrderCount;
    private Long fulfilledOrderCount;
    private Long afterSaleCount;
    private Long exceptionCount;
    private BigDecimal fulfillRate;
    private BigDecimal score;

    public Long getLeaderId() { return leaderId; }
    public void setLeaderId(final Long leaderId) { this.leaderId = leaderId; }
    public String getLeaderNo() { return leaderNo; }
    public void setLeaderNo(final String leaderNo) { this.leaderNo = leaderNo; }
    public String getLeaderName() { return leaderName; }
    public void setLeaderName(final String leaderName) { this.leaderName = leaderName; }
    public Long getStationId() { return stationId; }
    public void setStationId(final Long stationId) { this.stationId = stationId; }
    public String getStationName() { return stationName; }
    public void setStationName(final String stationName) { this.stationName = stationName; }
    public Long getCityId() { return cityId; }
    public void setCityId(final Long cityId) { this.cityId = cityId; }
    public Long getTotalOrderCount() { return totalOrderCount; }
    public void setTotalOrderCount(final Long totalOrderCount) { this.totalOrderCount = totalOrderCount; }
    public Long getFulfilledOrderCount() { return fulfilledOrderCount; }
    public void setFulfilledOrderCount(final Long fulfilledOrderCount) { this.fulfilledOrderCount = fulfilledOrderCount; }
    public Long getAfterSaleCount() { return afterSaleCount; }
    public void setAfterSaleCount(final Long afterSaleCount) { this.afterSaleCount = afterSaleCount; }
    public Long getExceptionCount() { return exceptionCount; }
    public void setExceptionCount(final Long exceptionCount) { this.exceptionCount = exceptionCount; }
    public BigDecimal getFulfillRate() { return fulfillRate; }
    public void setFulfillRate(final BigDecimal fulfillRate) { this.fulfillRate = fulfillRate; }
    public BigDecimal getScore() { return score; }
    public void setScore(final BigDecimal score) { this.score = score; }
}
