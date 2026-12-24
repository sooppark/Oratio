package com.soo.oratio

import android.app.Application
import com.soo.oratio.app.AppGraph
import com.soo.oratio.app.AppGraphOwner
import com.soo.oratio.app.createAppGraph

/**
 * 프로세스 전체의 앱 그래프를 소유하므로 데이터베이스와 설정 DataStore가 한 번만 만들어지고
 * (DataStore는 파일마다 인스턴스 하나만 허용한다) Activity가 다시 만들어져도 살아남는다.
 * 알림 알람이 앱 화면 없이 프로세스만 깨우면 알림 리시버도 [AppGraphOwner]로 같은 그래프를 쓴다.
 */
class OratioApplication : Application(), AppGraphOwner {
    override val graph: AppGraph by lazy { createAppGraph(this, R.drawable.ic_stat_oratio) }
}
