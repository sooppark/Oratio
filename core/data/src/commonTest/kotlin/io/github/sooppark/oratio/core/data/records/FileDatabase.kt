package io.github.sooppark.oratio.core.data.records

/** [path]의 파일에 있는 데이터베이스다. 앱이 `oratio.db`를 여는 방식과 같게 연다(jvmTest, iosTest의 actual). */
internal expect fun fileOratioDatabase(path: String): OratioDatabase
