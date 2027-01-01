package kr.signal.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 발신번호 찾기: 개인 휴대전화 번호는 본문을 읽지 않는다(가상 번호) */
class FinanceHintTest {
    @Test fun personalMobileNumbers() {
        assertTrue(FinanceHint.isPersonalMobile("01000000000"))
        assertTrue(FinanceHint.isPersonalMobile("0110000000"))
        assertFalse(FinanceHint.isPersonalMobile("15880000"))   // 대표번호
        assertFalse(FinanceHint.isPersonalMobile("0200000000")) // 지역번호
        assertFalse(FinanceHint.isPersonalMobile("#CMB"))
    }
}
