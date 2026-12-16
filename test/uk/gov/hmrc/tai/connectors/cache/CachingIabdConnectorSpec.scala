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
import org.mockito.Mockito
import org.mockito.Mockito.{never, reset, times, verify, when}
import play.api.http.Status.OK
import play.api.libs.json.*
import uk.gov.hmrc.http.HttpResponse
import uk.gov.hmrc.mongo.cache.DataKey
import uk.gov.hmrc.tai.connectors.{CachingIabdConnector, IabdConnector}
import uk.gov.hmrc.tai.model.UpdateIabdEmployeeExpense
import uk.gov.hmrc.tai.model.domain.response.HodUpdateSuccess
import uk.gov.hmrc.tai.model.enums.APITypes
import uk.gov.hmrc.tai.model.tai.TaxYear
import uk.gov.hmrc.tai.repositories.cache.TaiSessionCacheRepository
import uk.gov.hmrc.tai.service.SensitiveFormatService
import uk.gov.hmrc.tai.service.SensitiveFormatService.SensitiveJsValue
import uk.gov.hmrc.tai.util.BaseSpec

import scala.concurrent.Future

class CachingIabdConnectorSpec extends BaseSpec {

  private val mockRepository = mock[TaiSessionCacheRepository]
  private val mockUnderlying = mock[IabdConnector]
  private val mockSensitiveFormatService = mock[SensitiveFormatService]

  private val sensitiveJsValueFormat: Format[SensitiveJsValue] =
    Format(Reads(json => JsSuccess(SensitiveJsValue(json))), Writes(_.decryptedValue))

  private lazy val sut = new CachingIabdConnector(
    mockUnderlying,
    new CachingConnector(mockRepository),
    mockSensitiveFormatService
  )

  private val taxYear = TaxYear()
  private val iabdType = "27"
  private val iabdJson: JsValue = Json.obj("iabdDetails" -> Json.arr())

  override def beforeEach(): Unit = {
    super.beforeEach()
    reset(mockRepository, mockUnderlying, mockSensitiveFormatService)
    when(mockSensitiveFormatService.sensitiveFormatJsValue[JsValue](any())).thenReturn(sensitiveJsValueFormat)
    when(mockRepository.putSession[SensitiveJsValue](DataKey(any()), any(), any())(any(), any()))
      .thenReturn(Future.successful(("", "")))
    when(mockRepository.deleteAllFromSession(any())).thenReturn(Future.successful(()))
    ()
  }

  "updateTaxCodeAmount" must {
    "clear the session cache before calling the underlying connector" in {
      when(mockUnderlying.updateTaxCodeAmount(any(), any(), any(), any(), any(), any())(any()))
        .thenReturn(Future.successful(HodUpdateSuccess))

      sut.updateTaxCodeAmount(nino, taxYear, 1, 2, 27, 30000).futureValue mustBe HodUpdateSuccess

      val order = Mockito.inOrder(mockRepository, mockUnderlying)
      order.verify(mockRepository).deleteAllFromSession(meq(nino))
      order
        .verify(mockUnderlying)
        .updateTaxCodeAmount(meq(nino), meq(taxYear), meq(1), meq(2), meq(27), meq(30000))(any())
    }
  }

  "updateExpensesData" must {
    "clear the session cache before calling the underlying connector" in {
      val expenses = UpdateIabdEmployeeExpense(100, None)
      val response = HttpResponse(OK, "")
      when(mockUnderlying.updateExpensesData(any(), any(), any(), any(), any(), any())(any()))
        .thenReturn(Future.successful(response))

      sut
        .updateExpensesData(nino, taxYear.year, 56, 1, expenses, APITypes.NpsIabdSpecificAPI)
        .futureValue mustBe response

      val order = Mockito.inOrder(mockRepository, mockUnderlying)
      order.verify(mockRepository).deleteAllFromSession(meq(nino))
      order
        .verify(mockUnderlying)
        .updateExpensesData(
          meq(nino),
          meq(taxYear.year),
          meq(56),
          meq(1),
          meq(expenses),
          meq(APITypes.NpsIabdSpecificAPI)
        )(
          any()
        )
    }
  }

  "getIabdsForType" must {
    "call the underlying connector and cache the result when nothing is cached" in {
      when(mockRepository.getFromSession[SensitiveJsValue](DataKey(any()), any())(any()))
        .thenReturn(Future.successful(None))
      when(mockUnderlying.getIabdsForType(meq(nino), meq(taxYear.year), meq(iabdType))(any()))
        .thenReturn(Future.successful(iabdJson))

      sut.getIabdsForType(nino, taxYear.year, iabdType).futureValue mustBe iabdJson

      verify(mockUnderlying, times(1)).getIabdsForType(meq(nino), meq(taxYear.year), meq(iabdType))(any())
      verify(mockRepository, times(1))
        .putSession[SensitiveJsValue](DataKey(meq(s"iabds-$nino-${taxYear.year}-$iabdType")), any(), meq(nino))(
          any(),
          any()
        )
    }

    "return the cached value without calling the underlying connector" in {
      when(mockRepository.getFromSession[SensitiveJsValue](DataKey(any()), any())(any()))
        .thenReturn(Future.successful(Some(SensitiveJsValue(iabdJson))))

      sut.getIabdsForType(nino, taxYear.year, iabdType).futureValue mustBe iabdJson

      verify(mockUnderlying, never()).getIabdsForType(any(), any(), any())(any())
      verify(mockRepository, never()).putSession[SensitiveJsValue](DataKey(any()), any(), any())(any(), any())
    }
  }
}
