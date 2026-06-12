package com.travel.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.travel.common.BusinessException;
import com.travel.common.ErrorCode;
import com.travel.entity.Coupon;
import com.travel.entity.PointsRecord;
import com.travel.entity.UserCoupon;
import com.travel.mapper.CouponMapper;
import com.travel.mapper.PointsRecordMapper;
import com.travel.mapper.UserCouponMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class CouponService {

    @Autowired private CouponMapper couponMapper;
    @Autowired private UserCouponMapper userCouponMapper;
    @Autowired private PointsRecordMapper pointsRecordMapper;

    @Transactional
    public UserCoupon claimCoupon(Long userId, Long couponId) {
        Coupon coupon = couponMapper.selectById(couponId);
        if (coupon == null || coupon.getStatus() != 1) {
            throw new BusinessException(ErrorCode.RES_001, "优惠券不存在或已下架");
        }
        LocalDateTime now = LocalDateTime.now();
        if (coupon.getStartTime() != null && now.isBefore(coupon.getStartTime())) {
            throw new BusinessException(ErrorCode.VAL_001, "优惠券活动尚未开始");
        }
        if (coupon.getEndTime() != null && now.isAfter(coupon.getEndTime())) {
            throw new BusinessException(ErrorCode.VAL_001, "优惠券已过期");
        }
        if (coupon.getClaimedCount() >= coupon.getTotalCount()) {
            throw new BusinessException(ErrorCode.VAL_001, "优惠券已被领完");
        }
        Long userClaimedCount = userCouponMapper.selectCount(
                new QueryWrapper<UserCoupon>().eq("user_id", userId).eq("coupon_id", couponId));
        if (userClaimedCount >= coupon.getPerUserLimit()) {
            throw new BusinessException(ErrorCode.VAL_001, "已达领取上限");
        }
        coupon.setClaimedCount(coupon.getClaimedCount() + 1);
        couponMapper.updateById(coupon);

        UserCoupon uc = new UserCoupon();
        uc.setUserId(userId);
        uc.setCouponId(couponId);
        uc.setStatus("UNUSED");
        uc.setClaimTime(now);
        userCouponMapper.insert(uc);
        return uc;
    }

    public List<UserCoupon> getAvailableCoupons(Long userId, String orderType, BigDecimal orderAmount) {
        List<UserCoupon> userCoupons = userCouponMapper.selectList(
                new QueryWrapper<UserCoupon>().eq("user_id", userId).eq("status", "UNUSED"));
        LocalDateTime now = LocalDateTime.now();
        userCoupons.removeIf(uc -> {
            Coupon coupon = couponMapper.selectById(uc.getCouponId());
            if (coupon == null || coupon.getStatus() != 1) return true;
            if (coupon.getEndTime() != null && now.isAfter(coupon.getEndTime())) return true;
            if (coupon.getCategory() != null && !coupon.getCategory().equals(orderType)) return true;
            if (coupon.getType().equals("FULL_REDUCTION") && orderAmount.compareTo(coupon.getMinAmount()) < 0) return true;
            uc.setCouponName(coupon.getName());
            uc.setCouponType(coupon.getType());
            uc.setCouponCategory(coupon.getCategory());
            uc.setDiscountValue(coupon.getDiscountValue());
            uc.setMinAmount(coupon.getMinAmount());
            uc.setEndTime(coupon.getEndTime());
            return false;
        });
        return userCoupons;
    }

    public BigDecimal calculateDiscount(Long userCouponId, BigDecimal orderAmount) {
        UserCoupon uc = userCouponMapper.selectById(userCouponId);
        if (uc == null || !"UNUSED".equals(uc.getStatus())) return BigDecimal.ZERO;
        Coupon coupon = couponMapper.selectById(uc.getCouponId());
        if (coupon == null) return BigDecimal.ZERO;
        if ("FULL_REDUCTION".equals(coupon.getType())) {
            if (orderAmount.compareTo(coupon.getMinAmount()) >= 0) {
                return coupon.getDiscountValue();
            }
        } else if ("DISCOUNT".equals(coupon.getType())) {
            BigDecimal discount = orderAmount.multiply(BigDecimal.ONE.subtract(coupon.getDiscountValue()));
            return discount.setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.ZERO;
    }

    @Transactional
    public void useCoupon(Long userCouponId, String orderNo, String orderType) {
        UserCoupon uc = userCouponMapper.selectById(userCouponId);
        if (uc == null || !"UNUSED".equals(uc.getStatus())) {
            throw new BusinessException(ErrorCode.VAL_001, "优惠券无效或已使用");
        }
        Coupon coupon = couponMapper.selectById(uc.getCouponId());
        if (coupon == null) throw new BusinessException(ErrorCode.RES_001, "优惠券不存在");
        LocalDateTime now = LocalDateTime.now();
        if (coupon.getEndTime() != null && now.isAfter(coupon.getEndTime())) {
            throw new BusinessException(ErrorCode.VAL_001, "优惠券已过期");
        }
        if (coupon.getCategory() != null && !coupon.getCategory().equals(orderType)) {
            throw new BusinessException(ErrorCode.VAL_001, "优惠券不适用于此类订单");
        }
        uc.setStatus("USED");
        uc.setUsedOrderNo(orderNo);
        uc.setUsedOrderType(orderType);
        uc.setUseTime(now);
        userCouponMapper.updateById(uc);

        coupon.setUsedCount(coupon.getUsedCount() + 1);
        couponMapper.updateById(coupon);
    }

    @Transactional
    public void earnPoints(Long userId, BigDecimal paidAmount, String orderNo, String desc) {
        int points = paidAmount.setScale(0, RoundingMode.FLOOR).intValue();
        if (points <= 0) return;
        PointsRecord record = new PointsRecord();
        record.setUserId(userId);
        record.setPoints(points);
        record.setType("EARN");
        record.setDescription(desc);
        record.setOrderNo(orderNo);
        record.setCreateTime(LocalDateTime.now());
        pointsRecordMapper.insert(record);
    }

    public int getUserPoints(Long userId) {
        List<PointsRecord> records = pointsRecordMapper.selectList(
                new QueryWrapper<PointsRecord>().eq("user_id", userId));
        int total = 0;
        for (PointsRecord r : records) {
            if ("EARN".equals(r.getType())) {
                total += r.getPoints();
            } else if ("DEDUCT".equals(r.getType())) {
                total -= r.getPoints();
            }
        }
        return Math.max(total, 0);
    }

    @Transactional
    public BigDecimal deductPoints(Long userId, int pointsToUse, String orderNo) {
        int available = getUserPoints(userId);
        if (pointsToUse > available) {
            throw new BusinessException(ErrorCode.VAL_001, "积分不足");
        }
        if (pointsToUse <= 0) return BigDecimal.ZERO;
        PointsRecord record = new PointsRecord();
        record.setUserId(userId);
        record.setPoints(pointsToUse);
        record.setType("DEDUCT");
        record.setDescription("订单积分抵扣");
        record.setOrderNo(orderNo);
        record.setCreateTime(LocalDateTime.now());
        pointsRecordMapper.insert(record);
        return new BigDecimal(pointsToUse).divide(new BigDecimal(100), 2, RoundingMode.HALF_UP);
    }

    @Transactional
    public void restoreCouponByOrderNo(String orderNo) {
        UserCoupon uc = userCouponMapper.selectOne(
                new QueryWrapper<UserCoupon>().eq("used_order_no", orderNo).eq("status", "USED"));
        if (uc != null) {
            uc.setStatus("UNUSED");
            uc.setUsedOrderNo(null);
            uc.setUsedOrderType(null);
            uc.setUseTime(null);
            userCouponMapper.updateById(uc);
            Coupon coupon = couponMapper.selectById(uc.getCouponId());
            if (coupon != null && coupon.getUsedCount() > 0) {
                coupon.setUsedCount(coupon.getUsedCount() - 1);
                couponMapper.updateById(coupon);
            }
        }
    }

    @Transactional
    public void restorePointsByOrderNo(Long userId, String orderNo) {
        List<PointsRecord> deducted = pointsRecordMapper.selectList(
                new QueryWrapper<PointsRecord>().eq("user_id", userId)
                        .eq("order_no", orderNo).eq("type", "DEDUCT"));
        for (PointsRecord pr : deducted) {
            PointsRecord restore = new PointsRecord();
            restore.setUserId(userId);
            restore.setPoints(pr.getPoints());
            restore.setType("EARN");
            restore.setDescription("订单取消/退款积分退还");
            restore.setOrderNo(orderNo);
            restore.setCreateTime(LocalDateTime.now());
            pointsRecordMapper.insert(restore);
        }
        List<PointsRecord> earned = pointsRecordMapper.selectList(
                new QueryWrapper<PointsRecord>().eq("user_id", userId)
                        .eq("order_no", orderNo).eq("type", "EARN")
                        .like("description", "订单返积分"));
        for (PointsRecord pr : earned) {
            PointsRecord deduct = new PointsRecord();
            deduct.setUserId(userId);
            deduct.setPoints(pr.getPoints());
            deduct.setType("DEDUCT");
            deduct.setDescription("订单取消/退款扣回返积分");
            deduct.setOrderNo(orderNo);
            deduct.setCreateTime(LocalDateTime.now());
            pointsRecordMapper.insert(deduct);
        }
    }
}
