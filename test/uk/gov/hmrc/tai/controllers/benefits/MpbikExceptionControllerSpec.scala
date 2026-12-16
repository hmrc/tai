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

package uk.gov.hmrc.tai.controllers.benefits

import cats.data.EitherT
import cats.instances.future.*
import org.mockito.ArgumentMatchers.{any, eq as meq}
import org.mockito.Mockito.{reset, when}
import play.api.libs.json.Json
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import uk.gov.hmrc.http.UpstreamErrorResponse
import uk.gov.hmrc.tai.config.CustomErrorHandler
import uk.gov.hmrc.tai.model.domain.benefits.{MpbikExceptionStatus, MpbikExceptions}
import uk.gov.hmrc.tai.model.tai.TaxYear
import uk.gov.hmrc.tai.service.benefits.MpbikExceptionService
import uk.gov.hmrc.tai.util.BaseSpec

class MpbikExceptionControllerSpec extends BaseSpec {

  val mockService: MpbikExceptionService = mock[MpbikExceptionService]
  val taxYear: TaxYear = TaxYear()

  lazy val sut = new MpbikExceptionController(
    mockService,
    loggedInAuthenticationAuthJourney,
    cc,
    inject[CustomErrorHandler]
  )

  override def beforeEach(): Unit = {
    super.beforeEach()
    reset(mockService)
    ()
  }

  "mpbikExceptionStatus" must {
    "return 200 with hasMpbikException true for an excepted employment" in {
      when(mockService.mpbikExceptionStatus(meq(nino), meq(taxYear), meq(1))(any()))
        .thenReturn(EitherT.rightT(MpbikExceptionStatus(1, hasMpbikException = true)))

      val result = sut.mpbikExceptionStatus(nino, taxYear, 1)(FakeRequest())

      status(result) mustBe OK
      contentAsJson(result) mustBe Json.obj(
        "data"  -> Json.obj("employmentId" -> 1, "hasMpbikException" -> true),
        "links" -> Json.arr()
      )
    }

    "return 200 with hasMpbikException false for an employment that is not excepted" in {
      when(mockService.mpbikExceptionStatus(meq(nino), meq(taxYear), meq(2))(any()))
        .thenReturn(EitherT.rightT(MpbikExceptionStatus(2, hasMpbikException = false)))

      val result = sut.mpbikExceptionStatus(nino, taxYear, 2)(FakeRequest())

      status(result) mustBe OK
      contentAsJson(result) mustBe Json.obj(
        "data"  -> Json.obj("employmentId" -> 2, "hasMpbikException" -> false),
        "links" -> Json.arr()
      )
    }

    List(
      BAD_REQUEST           -> BAD_REQUEST,
      INTERNAL_SERVER_ERROR -> BAD_GATEWAY,
      BAD_GATEWAY           -> BAD_GATEWAY,
      SERVICE_UNAVAILABLE   -> BAD_GATEWAY,
      TOO_MANY_REQUESTS     -> TOO_MANY_REQUESTS
    ).foreach { case (upstream, expected) =>
      s"return $expected when the service returns $upstream" in {
        when(mockService.mpbikExceptionStatus(meq(nino), meq(taxYear), meq(1))(any()))
          .thenReturn(EitherT.leftT(UpstreamErrorResponse("error", upstream)))

        status(sut.mpbikExceptionStatus(nino, taxYear, 1)(FakeRequest())) mustBe expected
      }
    }
  }

  "mpbikExceptions" must {
    "return 200 with the excepted employment ids" in {
      when(mockService.mpbikExceptions(meq(nino), meq(taxYear))(any()))
        .thenReturn(EitherT.rightT(MpbikExceptions(Seq(1, 3))))

      val result = sut.mpbikExceptions(nino, taxYear)(FakeRequest())

      status(result) mustBe OK
      contentAsJson(result) mustBe Json.obj(
        "data"  -> Json.obj("employmentIds" -> Json.arr(1, 3)),
        "links" -> Json.arr()
      )
    }

    "return 200 with an empty list when there are no exceptions" in {
      when(mockService.mpbikExceptions(meq(nino), meq(taxYear))(any()))
        .thenReturn(EitherT.rightT(MpbikExceptions(Seq.empty)))

      val result = sut.mpbikExceptions(nino, taxYear)(FakeRequest())

      status(result) mustBe OK
      contentAsJson(result) mustBe Json.obj(
        "data"  -> Json.obj("employmentIds" -> Json.arr()),
        "links" -> Json.arr()
      )
    }

    "return 502 when the service returns a 5xx" in {
      when(mockService.mpbikExceptions(meq(nino), meq(taxYear))(any()))
        .thenReturn(EitherT.leftT(UpstreamErrorResponse("error", INTERNAL_SERVER_ERROR)))

      status(sut.mpbikExceptions(nino, taxYear)(FakeRequest())) mustBe BAD_GATEWAY
    }
  }
}
