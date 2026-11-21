package com.soo.oratio.app

/**
 * 프로세스 전체의 [AppGraph]를 가진 Application이 구현한다. 알림 리시버는 앱 화면 없이 프로세스만 깨어날 수
 * 있어서 `context.applicationContext as AppGraphOwner`로 같은 그래프를 얻는다. DataStore는 프로세스당
 * 인스턴스가 하나여야 하므로 그래프는 Application 하나만 만든다.
 */
interface AppGraphOwner {
    val graph: AppGraph
}
