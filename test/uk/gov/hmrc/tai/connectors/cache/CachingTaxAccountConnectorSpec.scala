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

import org.mockito.ArgumentMatchers.{any, eq as meq}
import org.mockito.Mockito.{never, reset, times, verify, when}
import play.api.libs.json.*
import uk.gov.hmrc.mongo.cache.DataKey
import uk.gov.hmrc.tai.connectors.{CachingTaxAccountConnector, TaxAccountConnector}
import uk.gov.hmrc.tai.model.tai.TaxYear
import uk.gov.hmrc.tai.repositories.cache.TaiSessionCacheRepository
import uk.gov.hmrc.tai.service.SensitiveFormatService
import uk.gov.hmrc.tai.service.SensitiveFormatService.SensitiveJsValue
import uk.gov.hmrc.tai.util.BaseSpec

import scala.concurrent.Future

class CachingTaxAccountConnectorSpec extends BaseSpec {

  private val mockRepository = mock[TaiSessionCacheRepository]
  private val mockUnderlying = mock[TaxAccountConnector]
  private val mockSensitiveFormatService = mock[SensitiveFormatService]

  private val sensitiveJsValueFormat: Format[SensitiveJsValue] =
    Format(Reads(json => JsSuccess(SensitiveJsValue(json))), Writes(_.decryptedValue))

  private lazy val sut = new CachingTaxAccountConnector(
    mockUnderlying,
    new CachingConnector(mockRepository),
    mockSensitiveFormatService
  )

  private val taxYear = TaxYear()
  private val json: JsValue = Json.obj("some" -> "data")

  override def beforeEach(): Unit = {
    super.beforeEach()
    reset(mockRepository, mockUnderlying, mockSensitiveFormatService)
    when(mockSensitiveFormatService.sensitiveFormatJsValue[JsValue](any())).thenReturn(sensitiveJsValueFormat)
    when(mockRepository.putSession[SensitiveJsValue](DataKey(any()), any(), any())(any(), any()))
      .thenReturn(Future.successful(("", "")))
    ()
  }

  private def cacheIsEmpty(): Unit = {
    when(mockRepository.getFromSession[SensitiveJsValue](DataKey(any()), any())(any()))
      .thenReturn(Future.successful(None))
    ()
  }

  private def cacheContains(value: JsValue): Unit = {
    when(mockRepository.getFromSession[SensitiveJsValue](DataKey(any()), any())(any()))
      .thenReturn(Future.successful(Some(SensitiveJsValue(value))))
    ()
  }

  "taxAccount" must {
    "call the underlying connector and cache the result when nothing is cached" in {
      cacheIsEmpty()
      when(mockUnderlying.taxAccount(meq(nino), meq(taxYear))(any())).thenReturn(Future.successful(json))

      sut.taxAccount(nino, taxYear).futureValue mustBe json

      verify(mockUnderlying, times(1)).taxAccount(meq(nino), meq(taxYear))(any())
      verify(mockRepository, times(1))
        .putSession[SensitiveJsValue](DataKey(meq(s"tax-account-$nino-${taxYear.year}")), any(), meq(nino))(
          any(),
          any()
        )
    }

    "return the cached value without calling the underlying connector" in {
      cacheContains(json)

      sut.taxAccount(nino, taxYear).futureValue mustBe json

      verify(mockUnderlying, never()).taxAccount(any(), any())(any())
      verify(mockRepository, never()).putSession[SensitiveJsValue](DataKey(any()), any(), any())(any(), any())
    }

    "fail when the underlying connector fails and cache nothing" in {
      cacheIsEmpty()
      val error = new RuntimeException("boom")
      when(mockUnderlying.taxAccount(any(), any())(any())).thenReturn(Future.failed(error))

      sut.taxAccount(nino, taxYear).failed.futureValue mustBe error

      verify(mockRepository, never()).putSession[SensitiveJsValue](DataKey(any()), any(), any())(any(), any())
    }
  }

  "taxAccountHistory" must {
    "call the underlying connector and cache the result when nothing is cached" in {
      cacheIsEmpty()
      when(mockUnderlying.taxAccountHistory(meq(nino), meq(1))(any())).thenReturn(Future.successful(json))

      sut.taxAccountHistory(nino, 1).futureValue mustBe json

      verify(mockUnderlying, times(1)).taxAccountHistory(meq(nino), meq(1))(any())
      verify(mockRepository, times(1))
        .putSession[SensitiveJsValue](DataKey(meq(s"tax-account-history-$nino-1")), any(), meq(nino))(any(), any())
    }

    "return the cached value without calling the underlying connector" in {
      cacheContains(json)

      sut.taxAccountHistory(nino, 1).futureValue mustBe json

      verify(mockUnderlying, never()).taxAccountHistory(any(), any())(any())
    }
  }
}
