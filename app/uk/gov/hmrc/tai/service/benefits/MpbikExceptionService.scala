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
import com.google.inject.{Inject, Singleton}
import uk.gov.hmrc.domain.Nino
import uk.gov.hmrc.http.{HeaderCarrier, UpstreamErrorResponse}
import uk.gov.hmrc.tai.connectors.MpbikExceptionConnector
import uk.gov.hmrc.tai.model.domain.benefits.{MpbikExceptionStatus, MpbikExceptions}
import uk.gov.hmrc.tai.model.tai.TaxYear

import scala.concurrent.{ExecutionContext, Future}

@Singleton
class MpbikExceptionService @Inject() (connector: MpbikExceptionConnector)(implicit ec: ExecutionContext) {

  def mpbikExceptions(nino: Nino, year: TaxYear)(implicit
    hc: HeaderCarrier
  ): EitherT[Future, UpstreamErrorResponse, MpbikExceptions] =
    connector.getMpbikExceptions(nino, year)

  def mpbikExceptionStatus(nino: Nino, year: TaxYear, employmentId: Int)(implicit
    hc: HeaderCarrier
  ): EitherT[Future, UpstreamErrorResponse, MpbikExceptionStatus] =
    mpbikExceptions(nino, year).map { exceptions =>
      MpbikExceptionStatus(employmentId, exceptions.employmentIds.contains(employmentId))
    }
}
