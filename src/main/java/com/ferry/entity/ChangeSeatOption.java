package com.ferry.entity;

import java.math.BigDecimal;
import java.sql.Timestamp;

/** 改签目标：仍在售票的未来班次中的一个可售座位。 */
public class ChangeSeatOption {
    private int scheduleId;
    private String seatNo;
    private Timestamp departTime;
    private String routeName;
    private BigDecimal price;

    public int getScheduleId() { return scheduleId; }
    public void setScheduleId(int scheduleId) { this.scheduleId = scheduleId; }
    public String getSeatNo() { return seatNo; }
    public void setSeatNo(String seatNo) { this.seatNo = seatNo; }
    public Timestamp getDepartTime() { return departTime; }
    public void setDepartTime(Timestamp departTime) { this.departTime = departTime; }
    public String getRouteName() { return routeName; }
    public void setRouteName(String routeName) { this.routeName = routeName; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
}
