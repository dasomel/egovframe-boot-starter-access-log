package org.egovframe.boot.accesslog.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class EgovAccessLogIntegrityChainerTest {

    private final EgovAccessLogIntegrityChainer chainer = new EgovAccessLogIntegrityChainer();

    private static final Instant FIXED_TIME = Instant.parse("2026-07-03T01:00:00Z");

    @Test
    void computesDeterministicHashForSameInput() {
        String hash1 = chainer.computeHash("prevHash", "hong.gildong", FIXED_TIME, "127.0.0.1",
                "member-1", "회원정보 조회", "MemberService.getMember", EgovAccessLogResultStatus.SUCCESS);
        String hash2 = chainer.computeHash("prevHash", "hong.gildong", FIXED_TIME, "127.0.0.1",
                "member-1", "회원정보 조회", "MemberService.getMember", EgovAccessLogResultStatus.SUCCESS);

        assertThat(hash1).isEqualTo(hash2);
        assertThat(hash1).isNotBlank();
    }

    @Test
    void differentPreviousHashProducesDifferentRecordHash() {
        String hash1 = chainer.computeHash("prevHash-A", "hong.gildong", FIXED_TIME, "127.0.0.1",
                "member-1", "회원정보 조회", "MemberService.getMember", EgovAccessLogResultStatus.SUCCESS);
        String hash2 = chainer.computeHash("prevHash-B", "hong.gildong", FIXED_TIME, "127.0.0.1",
                "member-1", "회원정보 조회", "MemberService.getMember", EgovAccessLogResultStatus.SUCCESS);

        assertThat(hash1).isNotEqualTo(hash2);
    }

    @Test
    void differentRecordFieldsProduceDifferentHash() {
        String hash1 = chainer.computeHash("prevHash", "hong.gildong", FIXED_TIME, "127.0.0.1",
                "member-1", "회원정보 조회", "MemberService.getMember", EgovAccessLogResultStatus.SUCCESS);
        String hash2 = chainer.computeHash("prevHash", "hong.gildong", FIXED_TIME, "127.0.0.1",
                "member-2", "회원정보 조회", "MemberService.getMember", EgovAccessLogResultStatus.SUCCESS);

        assertThat(hash1).isNotEqualTo(hash2);
    }

    @Test
    void firstRecordAcceptsNullOrEmptyPreviousHash() {
        String hashWithNull = chainer.computeHash(null, "hong.gildong", FIXED_TIME, "127.0.0.1",
                "member-1", "회원정보 조회", "MemberService.getMember", EgovAccessLogResultStatus.SUCCESS);
        String hashWithEmpty = chainer.computeHash("", "hong.gildong", FIXED_TIME, "127.0.0.1",
                "member-1", "회원정보 조회", "MemberService.getMember", EgovAccessLogResultStatus.SUCCESS);

        assertThat(hashWithNull).isNotBlank();
        assertThat(hashWithNull).isEqualTo(hashWithEmpty);
    }
}
