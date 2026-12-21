import play.sbt.PlayImport.*
import sbt.*

object AppDependencies {

  private val playVersion = "play-30"
  private val bootstrapVersion = "10.10.0"
  private val mongoClientVersion = "3.2.0"

  val compile: Seq[ModuleID] = Seq(
    filters,
    ws,
    "uk.gov.hmrc"           %% s"bootstrap-backend-$playVersion"            % bootstrapVersion,
    "uk.gov.hmrc"           %% s"domain-$playVersion"                       % "13.0.0",
    "uk.gov.hmrc"           %% s"crypto-json-$playVersion"                  % "9.0.0",
    "org.typelevel"         %% "cats-core"                                  % "2.13.0",
    "uk.gov.hmrc"           %% s"mongo-feature-toggles-client-$playVersion" % mongoClientVersion,
    "org.typelevel"         %% "cats-effect"                                % "3.7.1",
    "org.apache.xmlgraphics" % "fop"                                        % "2.12"
  )

  val test: Seq[ModuleID] = Seq(
    "org.scalatestplus" %% "scalacheck-1-18"                                 % "3.2.19.0",
    "uk.gov.hmrc"       %% s"mongo-feature-toggles-client-test-$playVersion" % mongoClientVersion,
    "uk.gov.hmrc"       %% s"domain-test-$playVersion"                       % "13.0.0",
    "org.apache.pdfbox"  % "pdfbox"                                          % "3.0.8"
  ).map(_ % "test")

  val all: Seq[ModuleID] = compile ++ test
}
