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

package uk.gov.hmrc.tai.connectors.cache

import cats.data.EitherT
import cats.instances.future.*
import org.mockito.ArgumentMatchers.{any, eq as meq}
import org.mockito.Mockito.{never, reset, times, verify, when}
import play.api.http.Status.BAD_GATEWAY
import play.api.libs.json.Json
import uk.gov.hmrc.http.UpstreamErrorResponse
import uk.gov.hmrc.mongo.cache.DataKey
import uk.gov.hmrc.tai.connectors.{CachingEmploymentDetailsConnector, EmploymentDetailsConnector}
import uk.gov.hmrc.tai.model.HodResponse
import uk.gov.hmrc.tai.repositories.cache.TaiSessionCacheRepository
import uk.gov.hmrc.tai.service.SensitiveFormatService
import uk.gov.hmrc.tai.util.BaseSpec

import scala.concurrent.Future

class CachingEmploymentDetailsConnectorSpec extends BaseSpec {

  private val mockRepository = mock[TaiSessionCacheRepository]
  private val mockUnderlying = mock[EmploymentDetailsConnector]
  private val mockSensitiveFormatService = mock[SensitiveFormatService]

  private lazy val sut = new CachingEmploymentDetailsConnector(
    mockUnderlying,
    new CachingConnector(mockRepository),
    mockSensitiveFormatService
  )

  private val year = 2026
  private val hodResponse = HodResponse(Json.obj("employments" -> Json.arr()), Some(1))
  private val cacheKey = s"employment-details-$nino-$year"

  override def beforeEach(): Unit = {
    super.beforeEach()
    reset(mockRepository, mockUnderlying, mockSensitiveFormatService)
    when(mockSensitiveFormatService.sensitiveFormatFromReadsWrites[HodResponse](any(), any()))
      .thenReturn(HodResponse.format)
    when(mockRepository.putSession[HodResponse](DataKey(any()), any(), any())(any(), any()))
      .thenReturn(Future.successful(("", "")))
    ()
  }

  private def cacheIsEmpty(): Unit = {
    when(mockRepository.getFromSession[HodResponse](DataKey(any()), any())(any()))
      .thenReturn(Future.successful(None))
    ()
  }

  "getEmploymentDetailsAsEitherT" must {
    "call the underlying connector and cache a successful response when nothing is cached" in {
      cacheIsEmpty()
      when(mockUnderlying.getEmploymentDetailsAsEitherT(meq(nino), meq(year))(any()))
        .thenReturn(EitherT.rightT[Future, UpstreamErrorResponse](hodResponse))

      sut.getEmploymentDetailsAsEitherT(nino, year).value.futureValue mustBe Right(hodResponse)

      verify(mockUnderlying, times(1)).getEmploymentDetailsAsEitherT(meq(nino), meq(year))(any())
      verify(mockRepository, times(1))
        .putSession[HodResponse](DataKey(meq(cacheKey)), meq(hodResponse), meq(nino))(any(), any())
    }

    "return an upstream error without caching it" in {
      cacheIsEmpty()
      val error = UpstreamErrorResponse("error", BAD_GATEWAY)
      when(mockUnderlying.getEmploymentDetailsAsEitherT(any(), any())(any()))
        .thenReturn(EitherT.leftT[Future, HodResponse](error))

      sut.getEmploymentDetailsAsEitherT(nino, year).value.futureValue mustBe Left(error)

      verify(mockRepository, never()).putSession[HodResponse](DataKey(any()), any(), any())(any(), any())
    }

    "return the cached value without calling the underlying connector" in {
      when(mockRepository.getFromSession[HodResponse](DataKey(any()), any())(any()))
        .thenReturn(Future.successful(Some(hodResponse)))

      sut.getEmploymentDetailsAsEitherT(nino, year).value.futureValue mustBe Right(hodResponse)

      verify(mockUnderlying, never()).getEmploymentDetailsAsEitherT(any(), any())(any())
      verify(mockRepository, never()).putSession[HodResponse](DataKey(any()), any(), any())(any(), any())
    }
  }
}
