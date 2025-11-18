name := """tubelytics1.0"""
organization := "com.example"

version := "1.0-SNAPSHOT"

lazy val akkaVersion = "2.9.2"


lazy val root = (project in file(".")).enablePlugins(PlayJava)
  //.enablePlugins(PlayNettyServer).disablePlugins(PlayAkkaHttpServer) // uncomment to use the Netty backend

resolvers += "Akka library repository".at("https://repo.akka.io/maven")
fork := true
crossScalaVersions := Seq("2.13.14", "3.3.3")

scalaVersion := crossScalaVersions.value.head

libraryDependencies ++= Seq(
  guice,
  javaWs  // nables WSClient for making HTTP requests
)
libraryDependencies += ehcache

libraryDependencies += "com.google.code.gson" % "gson" % "2.8.9"

libraryDependencies += "org.mockito" % "mockito-core" % "4.0.0" % Test

libraryDependencies ++= Seq(
  // Testing libraries
  "org.scalatestplus.play" %% "scalatestplus-play" % "7.0.1" % Test,  // For testing Play Framework controllers
  "org.junit.jupiter" % "junit-jupiter-api" % "5.10.3" % Test,  // JUnit 5 for writing unit tests
  "org.junit.jupiter" % "junit-jupiter-engine" % "5.10.2" % Test,
//  "org.jacoco" % "org.jacoco.agent" % "0.8.12" % Test  // JaCoCo for test coverage
)
libraryDependencies ++= Seq(
  guice,
  javaWs,  // nables WSClient for making HTTP requests
  //  "com.typesafe.akka" %% "akka-actor-typed" % akkaVersion,
  //  "com.typesafe.akka" %% "akka-actor-testkit-typed" % akkaVersion,
)
libraryDependencies += ehcache

libraryDependencies ++= Seq(
  "com.typesafe.akka" %% "akka-actor" % "2.9.2",
  "com.typesafe.akka" %% "akka-actor-typed" % "2.9.2",
  "com.typesafe.akka" %% "akka-stream" % "2.9.2",
  "com.typesafe.akka" %% "akka-protobuf-v3" % "2.9.2",
  "com.typesafe.akka" %% "akka-serialization-jackson" % "2.9.2",
  "com.typesafe.akka" %% "akka-testkit" % "2.9.2" % Test
)

resolvers += "Akka library repository".at("https://repo.akka.io/maven")
