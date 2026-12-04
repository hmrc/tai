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

import cats.data.EitherT
import com.google.inject.{Inject, Singleton}
import play.api.Logging
import play.api.http.Status.{INTERNAL_SERVER_ERROR, NOT_FOUND}
import play.api.libs.json.JsError
import uk.gov.hmrc.domain.Nino
import uk.gov.hmrc.http.{HeaderCarrier, UpstreamErrorResponse}
import uk.gov.hmrc.tai.config.HipConfig
import uk.gov.hmrc.tai.model.domain.benefits.MpbikExceptions
import uk.gov.hmrc.tai.model.tai.TaxYear

import scala.concurrent.{ExecutionContext, Future}

@Singleton
class MpbikExceptionConnector @Inject() (httpHandler: HttpHandler, hipConfig: HipConfig)(implicit
  ec: ExecutionContext
) extends Logging {

  def mpbikExceptionsUrl(nino: Nino, year: TaxYear): String =
    s"${hipConfig.baseURL}/employee/$nino/payrolled-benefits-in-kind/${year.year}/exception"

  def getMpbikExceptions(nino: Nino, year: TaxYear)(implicit
    hc: HeaderCarrier
  ): EitherT[Future, UpstreamErrorResponse, MpbikExceptions] = {
    val headers = HipHeaders.get(hipConfig.originatorId, hc, Some((hipConfig.clientId, hipConfig.clientSecret)))

    httpHandler
      .getFromApiAsEitherT(mpbikExceptionsUrl(nino, year), headers)
      .subflatMap { response =>
        response.body.validate[MpbikExceptions](MpbikExceptions.hipReads(year)).asEither.left.map { errors =>
          val message = s"Unable to parse MPBiK exceptions response: ${JsError.toJson(errors)}"
          logger.error(message)
          UpstreamErrorResponse(message, INTERNAL_SERVER_ERROR)
        }
      }
      .leftFlatMap {
        case error if error.statusCode == NOT_FOUND =>
          EitherT.rightT[Future, UpstreamErrorResponse](MpbikExceptions(Seq.empty))
        case error =>
          EitherT.leftT[Future, MpbikExceptions](error)
      }
  }
}
