package io.github.sooppark.oratio.core.data.records

/** 운영과 같은 드라이버와 설정으로 만든 새 인메모리 데이터베이스다(jvmTest, iosTest의 actual). */
internal expect fun inMemoryOratioDatabase(): OratioDatabase
