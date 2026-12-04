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

package uk.gov.hmrc.tai.service.benefits

import cats.data.EitherT
import cats.instances.future.*
import org.mockito.ArgumentMatchers.{any, eq as meq}
import org.mockito.Mockito.{reset, when}
import play.api.http.Status.BAD_GATEWAY
import uk.gov.hmrc.http.UpstreamErrorResponse
import uk.gov.hmrc.tai.connectors.MpbikExceptionConnector
import uk.gov.hmrc.tai.model.domain.benefits.{MpbikExceptionStatus, MpbikExceptions}
import uk.gov.hmrc.tai.model.tai.TaxYear
import uk.gov.hmrc.tai.util.BaseSpec

import scala.concurrent.Future

class MpbikExceptionServiceSpec extends BaseSpec {

  val mockConnector: MpbikExceptionConnector = mock[MpbikExceptionConnector]
  lazy val sut = new MpbikExceptionService(mockConnector)
  val taxYear: TaxYear = TaxYear()

  override def beforeEach(): Unit = {
    super.beforeEach()
    reset(mockConnector)
    ()
  }

  def connectorReturns(result: Either[UpstreamErrorResponse, MpbikExceptions]): Unit = {
    when(mockConnector.getMpbikExceptions(meq(nino), meq(taxYear))(any()))
      .thenReturn(EitherT[Future, UpstreamErrorResponse, MpbikExceptions](Future.successful(result)))
    ()
  }

  "mpbikExceptions" must {
    "return the employment ids from the connector" in {
      connectorReturns(Right(MpbikExceptions(Seq(1, 2))))

      sut.mpbikExceptions(nino, taxYear).value.futureValue mustBe Right(MpbikExceptions(Seq(1, 2)))
    }
  }

  "mpbikExceptionStatus" must {
    "return true when the employment id is in the exceptions list" in {
      connectorReturns(Right(MpbikExceptions(Seq(1, 2))))

      sut.mpbikExceptionStatus(nino, taxYear, 2).value.futureValue mustBe Right(MpbikExceptionStatus(2, true))
    }

    "return false when the employment id is not in the exceptions list" in {
      connectorReturns(Right(MpbikExceptions(Seq(1, 2))))

      sut.mpbikExceptionStatus(nino, taxYear, 3).value.futureValue mustBe Right(MpbikExceptionStatus(3, false))
    }

    "return false when there are no exceptions" in {
      connectorReturns(Right(MpbikExceptions(Seq.empty)))

      sut.mpbikExceptionStatus(nino, taxYear, 1).value.futureValue mustBe Right(MpbikExceptionStatus(1, false))
    }

    "pass upstream errors through" in {
      val error = UpstreamErrorResponse("error", BAD_GATEWAY)
      connectorReturns(Left(error))

      sut.mpbikExceptionStatus(nino, taxYear, 1).value.futureValue mustBe Left(error)
    }
  }
}
