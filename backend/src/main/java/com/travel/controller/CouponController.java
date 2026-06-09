package com.travel.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.travel.common.CurrentUserHolder;
import com.travel.common.Result;
import com.travel.entity.*;
import com.travel.mapper.CouponMapper;
import com.travel.mapper.PointsRecordMapper;
import com.travel.mapper.UserCouponMapper;
import com.travel.service.CouponService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/user/coupon")
public class CouponController {

    @Autowired private CouponService couponService;
    @Autowired private CouponMapper couponMapper;
    @Autowired private UserCouponMapper userCouponMapper;
    @Autowired private PointsRecordMapper pointsRecordMapper;

    @GetMapping("/available")
    public Result<List<Coupon>> availableCoupons() {
        LocalDateTime now = LocalDateTime.now();
        QueryWrapper<Coupon> w = new QueryWrapper<>();
        w.eq("status", 1)
         .le("start_time", now)
         .ge("end_time", now)
         .apply("claimed_count < total_count");
        List<Coupon> coupons = couponMapper.selectList(w);
        SysUser me = CurrentUserHolder.get();
        if (me != null) {
            for (Coupon c : coupons) {
                Long claimed = userCouponMapper.selectCount(
                        new QueryWrapper<UserCoupon>().eq("user_id", me.getId()).eq("coupon_id", c.getId()));
                c.setClaimedCount(claimed.intValue());
            }
        }
        return Result.success(coupons);
    }

    @PostMapping("/claim/{couponId}")
    public Result<UserCoupon> claimCoupon(@PathVariable Long couponId) {
        SysUser me = CurrentUserHolder.require();
        UserCoupon uc = couponService.claimCoupon(me.getId(), couponId);
        return Result.success(uc);
    }

    @GetMapping("/mine")
    public Result<List<UserCoupon>> myCoupons(@RequestParam(required = false) String status) {
        SysUser me = CurrentUserHolder.require();
        QueryWrapper<UserCoupon> w = new QueryWrapper<>();
        w.eq("user_id", me.getId());
        if (status != null && !status.isEmpty()) w.eq("status", status);
        w.orderByDesc("claim_time");
        List<UserCoupon> list = userCouponMapper.selectList(w);
        for (UserCoupon uc : list) {
            Coupon coupon = couponMapper.selectById(uc.getCouponId());
            if (coupon != null) {
                uc.setCouponName(coupon.getName());
                uc.setCouponType(coupon.getType());
                uc.setCouponCategory(coupon.getCategory());
                uc.setDiscountValue(coupon.getDiscountValue());
                uc.setMinAmount(coupon.getMinAmount());
                uc.setEndTime(coupon.getEndTime());
            }
        }
        return Result.success(list);
    }

    @GetMapping("/usable")
    public Result<List<UserCoupon>> usableCoupons(@RequestParam String orderType,
                                                   @RequestParam BigDecimal orderAmount) {
        SysUser me = CurrentUserHolder.require();
        List<UserCoupon> list = couponService.getAvailableCoupons(me.getId(), orderType, orderAmount);
        return Result.success(list);
    }

    @GetMapping("/points")
    public Result<Map<String, Object>> myPoints() {
        SysUser me = CurrentUserHolder.require();
        int points = couponService.getUserPoints(me.getId());
        Map<String, Object> res = new HashMap<>();
        res.put("points", points);
        res.put("cashValue", new BigDecimal(points).divide(new BigDecimal(100), 2, java.math.RoundingMode.HALF_UP));
        return Result.success(res);
    }

    @GetMapping("/points/records")
    public Result<Page<PointsRecord>> pointsRecords(@RequestParam(defaultValue = "1") long page,
                                                     @RequestParam(defaultValue = "10") long size) {
        SysUser me = CurrentUserHolder.require();
        return Result.success(pointsRecordMapper.selectPage(new Page<>(page, size),
                new QueryWrapper<PointsRecord>().eq("user_id", me.getId()).orderByDesc("create_time")));
    }
}
