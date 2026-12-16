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

package uk.gov.hmrc.tai.model.domain.benefits

import play.api.libs.functional.syntax.*
import play.api.libs.json.*
import uk.gov.hmrc.tai.model.tai.TaxYear

import java.time.LocalDate

final case class MpbikExceptionItem(employmentSequenceNumber: Int, startDate: LocalDate, endDate: Option[LocalDate]) {

  def isLiveIn(taxYear: TaxYear): Boolean =
    !startDate.isAfter(taxYear.end) && endDate.forall(end => !end.isBefore(taxYear.start))
}

object MpbikExceptionItem {
  val hipReads: Reads[MpbikExceptionItem] = (
    (__ \ "employmentSequenceNumber").read[Int] and
      (__ \ "startDate").read[LocalDate] and
      (__ \ "endDate").readNullable[LocalDate]
  )(MpbikExceptionItem.apply _)
}

final case class MpbikExceptions(employmentIds: Seq[Int])

object MpbikExceptions {

  implicit val format: OFormat[MpbikExceptions] = Json.format[MpbikExceptions]

  def hipReads(taxYear: TaxYear): Reads[MpbikExceptions] =
    (__ \ "exceptions")
      .readWithDefault[Seq[MpbikExceptionItem]](Seq.empty)(Reads.seq(MpbikExceptionItem.hipReads))
      .map(items => MpbikExceptions(items.filter(_.isLiveIn(taxYear)).map(_.employmentSequenceNumber).distinct))
}

final case class MpbikExceptionStatus(employmentId: Int, hasMpbikException: Boolean)

object MpbikExceptionStatus {
  implicit val format: OFormat[MpbikExceptionStatus] = Json.format[MpbikExceptionStatus]
}
