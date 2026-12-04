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

import com.google.inject.{Inject, Singleton}
import play.api.libs.json.Json
import play.api.mvc.{Action, AnyContent, ControllerComponents}
import uk.gov.hmrc.domain.Nino
import uk.gov.hmrc.play.bootstrap.backend.controller.BackendController
import uk.gov.hmrc.tai.config.CustomErrorHandler
import uk.gov.hmrc.tai.controllers.auth.AuthJourney
import uk.gov.hmrc.tai.model.api.ApiResponse
import uk.gov.hmrc.tai.model.tai.TaxYear
import uk.gov.hmrc.tai.service.benefits.MpbikExceptionService

import scala.concurrent.ExecutionContext

@Singleton
class MpbikExceptionController @Inject() (
  mpbikExceptionService: MpbikExceptionService,
  authentication: AuthJourney,
  cc: ControllerComponents,
  customErrorHandler: CustomErrorHandler
)(implicit ec: ExecutionContext)
    extends BackendController(cc) {

  def mpbikExceptionStatus(nino: Nino, year: TaxYear, employmentId: Int): Action[AnyContent] =
    authentication.authWithUserDetails(nino).async { implicit request =>
      mpbikExceptionService
        .mpbikExceptionStatus(nino, year, employmentId)
        .bimap(
          error => customErrorHandler.handleControllerErrorStatuses(error),
          status => Ok(Json.toJson(ApiResponse(status, Nil)))
        )
        .merge
    }

  def mpbikExceptions(nino: Nino, year: TaxYear): Action[AnyContent] =
    authentication.authWithUserDetails(nino).async { implicit request =>
      mpbikExceptionService
        .mpbikExceptions(nino, year)
        .bimap(
          error => customErrorHandler.handleControllerErrorStatuses(error),
          exceptions => Ok(Json.toJson(ApiResponse(exceptions, Nil)))
        )
        .merge
    }
}
