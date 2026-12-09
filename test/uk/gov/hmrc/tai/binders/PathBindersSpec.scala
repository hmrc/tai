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

package uk.gov.hmrc.tai.binders

import org.scalatestplus.play.PlaySpec
import uk.gov.hmrc.domain.Nino
import uk.gov.hmrc.tai.model.domain.EmploymentIncome
import uk.gov.hmrc.tai.model.domain.income.{Ceased, Live}
import uk.gov.hmrc.tai.model.tai.TaxYear

class PathBindersSpec extends PlaySpec {

  "NinoBinder" must {
    "bind a valid nino" in {
      NinoBinder.bind("nino", "AA000003A") mustBe Right(Nino("AA000003A"))
    }

    "return an error for an invalid nino" in {
      NinoBinder.bind("nino", "not-a-nino") mustBe Left(
        "Cannot parse parameter 'nino' with value 'not-a-nino' as 'Nino'"
      )
    }

    "unbind a nino to its value" in {
      NinoBinder.unbind("nino", Nino("AA000003A")) mustBe "AA000003A"
    }
  }

  "TaxCodeIncomeStatusBinder" must {
    "bind a valid status" in {
      TaxCodeIncomeStatusBinder.bind("status", "Live") mustBe Right(Live)
      TaxCodeIncomeStatusBinder.bind("status", "Ceased") mustBe Right(Ceased)
    }

    "return an error for an unknown status" in {
      TaxCodeIncomeStatusBinder.bind("status", "Unknown") mustBe
        Left("Cannot parse parameter 'status' with value 'Unknown' as 'TaxCodeIncomeStatus'")
    }

    "unbind a status to its name" in {
      TaxCodeIncomeStatusBinder.unbind("status", Live) mustBe "Live"
    }
  }

  "TaxCodeIncomeComponentBinder" must {
    "bind a valid income component type" in {
      TaxCodeIncomeComponentBinder.bind("incomeType", "EmploymentIncome") mustBe Right(EmploymentIncome)
    }

    "return an error for an unknown income component type" in {
      TaxCodeIncomeComponentBinder.bind("incomeType", "Unknown") mustBe
        Left("Cannot parse parameter 'incomeType' with value 'Unknown' as 'TaxCodeIncomeComponentType'")
    }

    "unbind an income component type to its name" in {
      TaxCodeIncomeComponentBinder.unbind("incomeType", EmploymentIncome) mustBe "EmploymentIncome"
    }
  }

  "TaxYearBinder" must {
    "unbind a tax year to its four digit range" in {
      TaxYearBinder.unbind("year", TaxYear(2026)) mustBe TaxYear(2026).fourDigitRange
    }
  }
}
