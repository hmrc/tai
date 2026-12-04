/*
 * Copyright 2026 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package uk.gov.hmrc.tai.connectors

import com.github.tomakehurst.wiremock.client.WireMock.*
import play.api.http.Status.*
import uk.gov.hmrc.http.{HeaderNames, UpstreamErrorResponse}
import uk.gov.hmrc.tai.model.domain.benefits.MpbikExceptions
import uk.gov.hmrc.tai.model.tai.TaxYear

import java.nio.charset.StandardCharsets
import java.time.LocalDate
import java.util.Base64

class MpbikExceptionConnectorSpec extends ConnectorBaseSpec {

  lazy val sut: MpbikExceptionConnector = inject[MpbikExceptionConnector]

  val taxYear: TaxYear = TaxYear()
  val url: String = s"/v1/api/employee/${nino.nino}/payrolled-benefits-in-kind/${taxYear.year}/exception"
  val token: String =
    "Basic " + Base64.getEncoder.encodeToString("clientId:clientSecret".getBytes(StandardCharsets.UTF_8))

  def exception(empSeqNo: Int, startDate: LocalDate, endDate: Option[LocalDate] = None): String = {
    val endDateField = endDate.fold("")(date => "\"endDate\": \"" + date.toString + "\",")
    s"""{
       |  "employmentSequenceNumber": $empSeqNo,
       |  "startDate": "$startDate",
       |  $endDateField
       |  "worksNumber": "12345",
       |  "employmentIdentifier": "0010123456789",
       |  "employerReference": "123/A56789",
       |  "payeSchemeOperatorName": "Scheme X"
       |}""".stripMargin
  }

  def responseBody(exceptions: String*): String =
    s"""{
       |  "identifier": "${nino.nino}",
       |  "taxYear": ${taxYear.year},
       |  "exceptions": [${exceptions.mkString(",")}]
       |}""".stripMargin

  def stubHip(status: Int, body: String = ""): Unit = {
    server.stubFor(
      get(urlEqualTo(url))
        .willReturn(aResponse().withStatus(status).withBody(body))
    )
    ()
  }

  "getMpbikExceptions" must {
    "return the excepted employment ids and send the HIP headers" in {
      stubHip(
        OK,
        responseBody(
          exception(1, taxYear.start),
          exception(3, taxYear.start.minusYears(1)),
          exception(3, taxYear.start, Some(taxYear.end))
        )
      )

      sut.getMpbikExceptions(nino, taxYear).value.futureValue mustBe Right(MpbikExceptions(Seq(1, 3)))

      server.verify(
        getRequestedFor(urlEqualTo(url))
          .withHeader("Authorization", equalTo(token))
          .withHeader("Gov-Uk-Originator-Id", equalTo(hipOriginatorId))
          .withHeader(HeaderNames.xSessionId, equalTo(sessionId))
          .withHeader(HeaderNames.xRequestId, equalTo(requestId))
          .withHeader("CorrelationId", matching("[0-9a-fA-F-]{36}"))
      )
    }

    "drop exceptions that are not live in the tax year" in {
      stubHip(
        OK,
        responseBody(
          exception(1, taxYear.start.minusYears(2), Some(taxYear.start.minusDays(1))),
          exception(2, taxYear.end.plusDays(1)),
          exception(3, taxYear.start.minusYears(1), Some(taxYear.start)),
          exception(4, taxYear.end)
        )
      )

      sut.getMpbikExceptions(nino, taxYear).value.futureValue mustBe Right(MpbikExceptions(Seq(3, 4)))
    }

    "return no ids when the exceptions list is missing" in {
      stubHip(OK, s"""{ "identifier": "${nino.nino}", "taxYear": ${taxYear.year} }""")

      sut.getMpbikExceptions(nino, taxYear).value.futureValue mustBe Right(MpbikExceptions(Seq.empty))
    }

    "return no ids when HIP returns 404" in {
      stubHip(NOT_FOUND, """{ "code": "404", "reason": "Not Found" }""")

      sut.getMpbikExceptions(nino, taxYear).value.futureValue mustBe Right(MpbikExceptions(Seq.empty))
    }

    "return a 500 Left when the response cannot be parsed" in {
      stubHip(OK, """{ "exceptions": [ { "employmentSequenceNumber": "one", "startDate": "2027-04-06" } ] }""")

      val result = sut.getMpbikExceptions(nino, taxYear).value.futureValue
      result.left.map(_.statusCode) mustBe Left(INTERNAL_SERVER_ERROR)
    }

    List(BAD_REQUEST, FORBIDDEN, INTERNAL_SERVER_ERROR, BAD_GATEWAY, SERVICE_UNAVAILABLE).foreach {
      httpStatus =>
        s"return a Left when HIP returns $httpStatus" in {
          stubHip(httpStatus, "error")

          val result = sut.getMpbikExceptions(nino, taxYear).value.futureValue
          result mustBe a[Left[UpstreamErrorResponse, _]]
          result.left.map(_.statusCode) mustBe Left(httpStatus)
        }
    }
  }
}
