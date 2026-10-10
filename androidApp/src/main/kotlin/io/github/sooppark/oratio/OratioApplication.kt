package io.github.sooppark.oratio

import android.app.Application
import io.github.sooppark.oratio.app.AppGraph
import io.github.sooppark.oratio.app.createAppGraph

/**
 * 프로세스 전체의 앱 그래프를 소유하므로 데이터베이스와 설정 DataStore가 한 번만 만들어지고
 * (DataStore는 파일마다 인스턴스 하나만 허용한다) Activity가 다시 만들어져도 살아남는다.
 */
class OratioApplication : Application() {
    val graph: AppGraph by lazy { createAppGraph(this) }
}
