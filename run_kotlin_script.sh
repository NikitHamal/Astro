#!/bin/bash
wget -q https://github.com/JetBrains/kotlin/releases/download/v1.9.23/kotlin-compiler-1.9.23.zip
unzip -q kotlin-compiler-1.9.23.zip
./kotlinc/bin/kotlinc Benchmark.kt -include-runtime -d Benchmark.jar
java -jar Benchmark.jar
