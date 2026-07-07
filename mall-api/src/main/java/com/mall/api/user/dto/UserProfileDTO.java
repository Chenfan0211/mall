package com.mall.api.user.dto;

public class UserProfileDTO {

    private Long userId;
    private String nickname;
    private String avatarUrl;
    private String mobile;
    private Long memberLevel;
    private String memberLevelName;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(final Long userId) {
        this.userId = userId;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(final String nickname) {
        this.nickname = nickname;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public void setAvatarUrl(final String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }

    public String getMobile() {
        return mobile;
    }

    public void setMobile(final String mobile) {
        this.mobile = mobile;
    }

    public Long getMemberLevel() {
        return memberLevel;
    }

    public void setMemberLevel(final Long memberLevel) {
        this.memberLevel = memberLevel;
    }

    public String getMemberLevelName() {
        return memberLevelName;
    }

    public void setMemberLevelName(final String memberLevelName) {
        this.memberLevelName = memberLevelName;
    }
}
