package com.travel.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.travel.entity.*;
import com.travel.mapper.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class SocialService {

    @Autowired private UserFollowMapper userFollowMapper;
    @Autowired private SysUserMapper userMapper;
    @Autowired private TravelNoteMapper travelNoteMapper;
    @Autowired private TravelShareMapper travelShareMapper;
    @Autowired private RoutePlanMapper routePlanMapper;
    @Autowired private FavoriteMapper favoriteMapper;
    @Autowired private FeedCommentMapper feedCommentMapper;
    @Autowired private FeedLikeMapper feedLikeMapper;
    @Autowired private NotificationService notificationService;

    public boolean follow(Long followerId, Long followingId) {
        if (followerId.equals(followingId)) return false;
        Long count = userFollowMapper.selectCount(new QueryWrapper<UserFollow>()
                .eq("follower_id", followerId).eq("following_id", followingId));
        if (count > 0) return false;
        UserFollow uf = new UserFollow();
        uf.setFollowerId(followerId);
        uf.setFollowingId(followingId);
        uf.setCreateTime(LocalDateTime.now());
        userFollowMapper.insert(uf);

        // check if mutual
        Long reverseCount = userFollowMapper.selectCount(new QueryWrapper<UserFollow>()
                .eq("follower_id", followingId).eq("following_id", followerId));
        SysUser follower = userMapper.selectById(followerId);
        String followerName = follower != null ? follower.getNickname() : "用户";
        if (reverseCount > 0) {
            notificationService.send(followingId, "SOCIAL", "新增好友",
                    followerName + " 关注了您，你们已成为好友！", followerId, "USER");
            notificationService.send(followerId, "SOCIAL", "新增好友",
                    "您与 " + getUserNickname(followingId) + " 已成为好友！", followingId, "USER");
        } else {
            notificationService.send(followingId, "SOCIAL", "新增粉丝",
                    followerName + " 关注了您", followerId, "USER");
        }
        return true;
    }

    public boolean unfollow(Long followerId, Long followingId) {
        int rows = userFollowMapper.delete(new QueryWrapper<UserFollow>()
                .eq("follower_id", followerId).eq("following_id", followingId));
        return rows > 0;
    }

    public boolean isFollowing(Long followerId, Long followingId) {
        return userFollowMapper.selectCount(new QueryWrapper<UserFollow>()
                .eq("follower_id", followerId).eq("following_id", followingId)) > 0;
    }

    public List<Map<String, Object>> getFollowingList(Long userId) {
        List<UserFollow> list = userFollowMapper.selectList(new QueryWrapper<UserFollow>()
                .eq("follower_id", userId).orderByDesc("create_time"));
        return list.stream().map(f -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", f.getId());
            m.put("userId", f.getFollowingId());
            m.put("createTime", f.getCreateTime());
            SysUser u = userMapper.selectById(f.getFollowingId());
            if (u != null) {
                m.put("nickname", u.getNickname());
                m.put("avatar", u.getAvatar());
                m.put("username", u.getUsername());
            }
            m.put("mutual", userFollowMapper.selectCount(new QueryWrapper<UserFollow>()
                    .eq("follower_id", f.getFollowingId()).eq("following_id", userId)) > 0);
            return m;
        }).collect(Collectors.toList());
    }

    public List<Map<String, Object>> getFollowerList(Long userId) {
        List<UserFollow> list = userFollowMapper.selectList(new QueryWrapper<UserFollow>()
                .eq("following_id", userId).orderByDesc("create_time"));
        return list.stream().map(f -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", f.getId());
            m.put("userId", f.getFollowerId());
            m.put("createTime", f.getCreateTime());
            SysUser u = userMapper.selectById(f.getFollowerId());
            if (u != null) {
                m.put("nickname", u.getNickname());
                m.put("avatar", u.getAvatar());
                m.put("username", u.getUsername());
            }
            m.put("mutual", userFollowMapper.selectCount(new QueryWrapper<UserFollow>()
                    .eq("follower_id", userId).eq("following_id", f.getFollowerId())) > 0);
            return m;
        }).collect(Collectors.toList());
    }

    public long getFollowingCount(Long userId) {
        return userFollowMapper.selectCount(new QueryWrapper<UserFollow>().eq("follower_id", userId));
    }

    public long getFollowerCount(Long userId) {
        return userFollowMapper.selectCount(new QueryWrapper<UserFollow>().eq("following_id", userId));
    }

    public List<Map<String, Object>> getFeed(Long userId, int page, int size) {
        List<UserFollow> followings = userFollowMapper.selectList(
                new QueryWrapper<UserFollow>().eq("follower_id", userId));
        if (followings.isEmpty()) return Collections.emptyList();
        List<Long> followingIds = followings.stream().map(UserFollow::getFollowingId).collect(Collectors.toList());

        List<Map<String, Object>> feeds = new ArrayList<>();

        // notes from followed users
        List<TravelNote> notes = travelNoteMapper.selectList(new QueryWrapper<TravelNote>()
                .in("user_id", followingIds).eq("status", 1).eq("audit_status", 1)
                .orderByDesc("create_time").last("LIMIT 50"));
        for (TravelNote n : notes) {
            Map<String, Object> item = new HashMap<>();
            item.put("feedType", "NOTE");
            item.put("feedId", n.getId());
            item.put("userId", n.getUserId());
            item.put("title", n.getTitle());
            item.put("cover", n.getCover());
            item.put("city", n.getCity());
            item.put("content", n.getContent() != null && n.getContent().length() > 100
                    ? n.getContent().substring(0, 100) + "..." : n.getContent());
            item.put("likeCount", n.getLikeCount());
            item.put("createTime", n.getCreateTime());
            fillUserInfo(item, n.getUserId());
            feeds.add(item);
        }

        // shares from followed users
        List<TravelShare> shares = travelShareMapper.selectList(new QueryWrapper<TravelShare>()
                .in("user_id", followingIds).eq("status", 1).eq("audit_status", 1)
                .orderByDesc("create_time").last("LIMIT 50"));
        for (TravelShare s : shares) {
            Map<String, Object> item = new HashMap<>();
            item.put("feedType", "SHARE");
            item.put("feedId", s.getId());
            item.put("userId", s.getUserId());
            item.put("title", s.getTitle());
            item.put("cover", s.getCover());
            item.put("city", s.getCity());
            item.put("content", s.getContent() != null && s.getContent().length() > 100
                    ? s.getContent().substring(0, 100) + "..." : s.getContent());
            item.put("likeCount", s.getLikeCount());
            item.put("createTime", s.getCreateTime());
            fillUserInfo(item, s.getUserId());
            feeds.add(item);
        }

        // route plans (published) from followed users
        List<RoutePlan> plans = routePlanMapper.selectList(new QueryWrapper<RoutePlan>()
                .in("user_id", followingIds).eq("status", "PUBLISHED")
                .orderByDesc("create_time").last("LIMIT 50"));
        for (RoutePlan p : plans) {
            Map<String, Object> item = new HashMap<>();
            item.put("feedType", "ROUTE_PLAN");
            item.put("feedId", p.getId());
            item.put("userId", p.getUserId());
            item.put("title", p.getTitle());
            item.put("city", p.getCity());
            item.put("createTime", p.getCreateTime());
            fillUserInfo(item, p.getUserId());
            feeds.add(item);
        }

        // favorites from followed users
        List<Favorite> favorites = favoriteMapper.selectList(new QueryWrapper<Favorite>()
                .in("user_id", followingIds).orderByDesc("create_time").last("LIMIT 50"));
        for (Favorite f : favorites) {
            Map<String, Object> item = new HashMap<>();
            item.put("feedType", "FAVORITE");
            item.put("feedId", f.getId());
            item.put("userId", f.getUserId());
            item.put("title", f.getTargetName());
            item.put("cover", f.getTargetCover());
            item.put("targetType", f.getTargetType());
            item.put("targetId", f.getTargetId());
            item.put("createTime", f.getCreateTime());
            fillUserInfo(item, f.getUserId());
            feeds.add(item);
        }

        // sort by createTime desc
        feeds.sort((a, b) -> {
            LocalDateTime ta = (LocalDateTime) a.get("createTime");
            LocalDateTime tb = (LocalDateTime) b.get("createTime");
            if (ta == null && tb == null) return 0;
            if (ta == null) return 1;
            if (tb == null) return -1;
            return tb.compareTo(ta);
        });

        // paginate
        int start = (page - 1) * size;
        if (start >= feeds.size()) return Collections.emptyList();
        int end = Math.min(start + size, feeds.size());
        List<Map<String, Object>> paged = feeds.subList(start, end);

        // fill like count for each feed item
        for (Map<String, Object> item : paged) {
            String feedType = (String) item.get("feedType");
            Long feedId = (Long) item.get("feedId");
            Long likeCount = feedLikeMapper.selectCount(new QueryWrapper<FeedLike>()
                    .eq("feed_type", feedType).eq("feed_id", feedId));
            item.put("feedLikeCount", likeCount);
            item.put("liked", feedLikeMapper.selectCount(new QueryWrapper<FeedLike>()
                    .eq("feed_type", feedType).eq("feed_id", feedId).eq("user_id", userId)) > 0);
        }

        return paged;
    }

    public void likeFeed(Long userId, String feedType, Long feedId) {
        Long count = feedLikeMapper.selectCount(new QueryWrapper<FeedLike>()
                .eq("feed_type", feedType).eq("feed_id", feedId).eq("user_id", userId));
        if (count > 0) return;
        FeedLike like = new FeedLike();
        like.setFeedType(feedType);
        like.setFeedId(feedId);
        like.setUserId(userId);
        like.setCreateTime(LocalDateTime.now());
        feedLikeMapper.insert(like);
    }

    public void unlikeFeed(Long userId, String feedType, Long feedId) {
        feedLikeMapper.delete(new QueryWrapper<FeedLike>()
                .eq("feed_type", feedType).eq("feed_id", feedId).eq("user_id", userId));
    }

    public List<FeedComment> getFeedComments(String feedType, Long feedId) {
        List<FeedComment> comments = feedCommentMapper.selectList(new QueryWrapper<FeedComment>()
                .eq("feed_type", feedType).eq("feed_id", feedId).orderByDesc("create_time"));
        for (FeedComment c : comments) {
            SysUser u = userMapper.selectById(c.getUserId());
            if (u != null) {
                c.setNickname(u.getNickname());
                c.setAvatar(u.getAvatar());
            }
        }
        return comments;
    }

    public FeedComment postFeedComment(Long userId, String feedType, Long feedId, String content) {
        FeedComment c = new FeedComment();
        c.setFeedType(feedType);
        c.setFeedId(feedId);
        c.setUserId(userId);
        c.setContent(content);
        c.setCreateTime(LocalDateTime.now());
        c.setDeleted(0);
        feedCommentMapper.insert(c);
        SysUser u = userMapper.selectById(userId);
        if (u != null) {
            c.setNickname(u.getNickname());
            c.setAvatar(u.getAvatar());
        }
        return c;
    }

    public Map<String, Object> getUserProfile(Long targetUserId, Long currentUserId) {
        SysUser u = userMapper.selectById(targetUserId);
        if (u == null) return null;
        Map<String, Object> profile = new HashMap<>();
        profile.put("id", u.getId());
        profile.put("username", u.getUsername());
        profile.put("nickname", u.getNickname());
        profile.put("avatar", u.getAvatar());
        profile.put("followingCount", getFollowingCount(targetUserId));
        profile.put("followerCount", getFollowerCount(targetUserId));

        // public notes
        List<TravelNote> notes = travelNoteMapper.selectList(new QueryWrapper<TravelNote>()
                .eq("user_id", targetUserId).eq("status", 1).eq("audit_status", 1)
                .orderByDesc("create_time"));
        profile.put("notes", notes);
        profile.put("noteCount", notes.size());

        // public shares
        List<TravelShare> shares = travelShareMapper.selectList(new QueryWrapper<TravelShare>()
                .eq("user_id", targetUserId).eq("status", 1).eq("audit_status", 1)
                .orderByDesc("create_time"));
        profile.put("shares", shares);
        profile.put("shareCount", shares.size());

        if (currentUserId != null && !currentUserId.equals(targetUserId)) {
            profile.put("isFollowing", isFollowing(currentUserId, targetUserId));
            profile.put("isFollower", isFollowing(targetUserId, currentUserId));
            profile.put("isFriend", isFollowing(currentUserId, targetUserId) && isFollowing(targetUserId, currentUserId));
        }
        return profile;
    }

    // Admin: get all follow relationships
    public List<Map<String, Object>> getAllFollowRelations() {
        List<UserFollow> all = userFollowMapper.selectList(new QueryWrapper<UserFollow>().orderByDesc("create_time"));
        return all.stream().map(f -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", f.getId());
            m.put("followerId", f.getFollowerId());
            m.put("followingId", f.getFollowingId());
            m.put("createTime", f.getCreateTime());
            SysUser follower = userMapper.selectById(f.getFollowerId());
            SysUser following = userMapper.selectById(f.getFollowingId());
            if (follower != null) { m.put("followerNickname", follower.getNickname()); m.put("followerUsername", follower.getUsername()); }
            if (following != null) { m.put("followingNickname", following.getNickname()); m.put("followingUsername", following.getUsername()); }
            return m;
        }).collect(Collectors.toList());
    }

    // Admin: detect abnormal follow patterns (users with unusually high follower growth)
    public List<Map<String, Object>> detectAbnormalFollows() {
        List<SysUser> users = userMapper.selectList(new QueryWrapper<SysUser>().eq("role", "USER"));
        List<Map<String, Object>> result = new ArrayList<>();
        for (SysUser u : users) {
            long followerCount = getFollowerCount(u.getId());
            long followingCount = getFollowingCount(u.getId());
            if (followerCount > 20 || followingCount > 50) {
                Map<String, Object> m = new HashMap<>();
                m.put("userId", u.getId());
                m.put("username", u.getUsername());
                m.put("nickname", u.getNickname());
                m.put("followerCount", followerCount);
                m.put("followingCount", followingCount);
                m.put("ratio", followingCount == 0 ? 0 : (double) followerCount / followingCount);
                // check recent 24h follow speed
                long recentFollowers = userFollowMapper.selectCount(new QueryWrapper<UserFollow>()
                        .eq("following_id", u.getId())
                        .ge("create_time", LocalDateTime.now().minusHours(24)));
                m.put("recent24hFollowers", recentFollowers);
                m.put("suspicious", recentFollowers > 10);
                result.add(m);
            }
        }
        result.sort((a, b) -> Long.compare((long) b.get("followerCount"), (long) a.get("followerCount")));
        return result;
    }

    private void fillUserInfo(Map<String, Object> item, Long userId) {
        SysUser u = userMapper.selectById(userId);
        if (u != null) {
            item.put("nickname", u.getNickname());
            item.put("avatar", u.getAvatar());
            item.put("username", u.getUsername());
        }
    }

    private String getUserNickname(Long userId) {
        SysUser u = userMapper.selectById(userId);
        return u != null ? u.getNickname() : "用户";
    }
}
