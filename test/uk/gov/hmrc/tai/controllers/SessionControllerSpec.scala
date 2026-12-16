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

package uk.gov.hmrc.tai.controllers

import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{reset, times, verify, when}
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import uk.gov.hmrc.tai.repositories.cache.TaiSessionCacheRepository
import uk.gov.hmrc.tai.util.BaseSpec

import scala.concurrent.Future

class SessionControllerSpec extends BaseSpec {

  private val mockRepository = mock[TaiSessionCacheRepository]

  private lazy val sut = new SessionController(mockRepository, loggedInAuthenticationAuthJourney, cc)

  override def beforeEach(): Unit = {
    super.beforeEach()
    reset(mockRepository)
    ()
  }

  "invalidateCache" must {
    "delete everything in the session cache for the user and return 202" in {
      when(mockRepository.deleteAllFromSession(any())).thenReturn(Future.successful(()))

      val result = sut.invalidateCache(FakeRequest("DELETE", "/tai/session-cache"))

      status(result) mustBe ACCEPTED
      verify(mockRepository, times(1)).deleteAllFromSession(any())
    }

    "fail when the session cache cannot be cleared" in {
      val error = new RuntimeException("mongo unavailable")
      when(mockRepository.deleteAllFromSession(any())).thenReturn(Future.failed(error))

      sut.invalidateCache(FakeRequest("DELETE", "/tai/session-cache")).failed.futureValue mustBe error
    }
  }
}
