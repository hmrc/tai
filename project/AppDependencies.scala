import play.sbt.PlayImport.*
import sbt.*

object AppDependencies {

  private val playVersion = "play-30"
  private val bootstrapVersion = "10.9.0"
  private val mongoClientVersion = "3.1.0"

  val compile: Seq[ModuleID] = Seq(
    filters,
    ws,
    "uk.gov.hmrc"           %% s"bootstrap-backend-$playVersion"            % bootstrapVersion,
    "uk.gov.hmrc"           %% s"domain-$playVersion"                       % "13.0.0",
    "uk.gov.hmrc"           %% s"crypto-json-$playVersion"                  % "8.4.0",
    "org.typelevel"         %% "cats-core"                                  % "2.13.0",
    "uk.gov.hmrc"           %% s"mongo-feature-toggles-client-$playVersion" % mongoClientVersion,
    "org.typelevel"         %% "cats-effect"                                % "3.6.3",
    "org.apache.xmlgraphics" % "fop"                                        % "2.11"
  )

  val test: Seq[ModuleID] = Seq(
    "org.scalatestplus" %% "scalacheck-1-18"                                 % "3.2.19.0",
    "uk.gov.hmrc"       %% s"mongo-feature-toggles-client-test-$playVersion" % mongoClientVersion,
    "uk.gov.hmrc"       %% s"domain-test-$playVersion"                       % "13.0.0",
    "org.apache.pdfbox"  % "pdfbox"                                          % "3.0.6"
  ).map(_ % "test")

  val all: Seq[ModuleID] = compile ++ test
}
