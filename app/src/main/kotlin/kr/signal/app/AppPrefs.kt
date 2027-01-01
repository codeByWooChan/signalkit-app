package kr.signal.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** 화면 관련 사용자 설정(수집 설정·이벤트 DB 와 분리) */
class AppPrefs(context: Context) {
    private val p = context.getSharedPreferences("signalkit_ui", Context.MODE_PRIVATE)

    /** 시작하기 체크리스트를 사용자가 접었는지(문제가 생기면 다시 표시) */
    var setupCollapsed by mutableStateOf(p.getBoolean("setup_collapsed", false))
        private set
    fun updateSetupCollapsed(v: Boolean) { setupCollapsed = v; p.edit().putBoolean("setup_collapsed", v).apply() }

    /**
     * 화면 캡처 허용(기본 꺼짐: 금융 알림 내용이 화면에 보일 수 있음).
     * 켜도 Android 13+ 에서는 최근 앱 미리보기는 계속 가린다.
     */
    var allowScreenCapture by mutableStateOf(p.getBoolean("allow_capture", false))
        private set
    fun updateAllowScreenCapture(v: Boolean) { allowScreenCapture = v; p.edit().putBoolean("allow_capture", v).apply() }

    /** 최근 검색어 저장 여부(기본 꺼짐: 검색어에 금액·가맹점이 들어갈 수 있음) */
    var saveRecentSearches by mutableStateOf(p.getBoolean("save_recent", false))
        private set
    var recentSearches by mutableStateOf(p.getString("recent", "").orEmpty().split('\n').filter { it.isNotBlank() })
        private set

    fun updateSaveRecentSearches(v: Boolean) {
        saveRecentSearches = v
        p.edit().putBoolean("save_recent", v).apply()
        if (!v) clearRecentSearches()
    }

    fun addRecentSearch(q: String) {
        if (!saveRecentSearches || q.isBlank()) return
        recentSearches = (listOf(q.trim()) + recentSearches.filter { it != q.trim() }).take(8)
        p.edit().putString("recent", recentSearches.joinToString("\n")).apply()
    }

    fun clearRecentSearches() { recentSearches = emptyList(); p.edit().remove("recent").apply() }
}
