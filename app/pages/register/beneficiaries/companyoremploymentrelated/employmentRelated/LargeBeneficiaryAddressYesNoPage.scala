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

package pages.register.beneficiaries.companyoremploymentrelated.employmentRelated

import errors.TrustErrors
import models.UserAnswers
import pages.QuestionPage
import play.api.libs.json.JsPath
import sections.beneficiaries.{Beneficiaries, LargeBeneficiaries}

final case class LargeBeneficiaryAddressYesNoPage(index: Int) extends QuestionPage[Boolean] {

  override def path: JsPath = JsPath \ Beneficiaries.toString \ LargeBeneficiaries.toString \ index \ toString

  override def toString: String = "addressYesNo"

  override def cleanup(value: Option[Boolean], userAnswers: UserAnswers): Either[TrustErrors, UserAnswers] =
    value match {
      case Some(false) =>
        userAnswers
          .remove(LargeBeneficiaryAddressUKYesNoPage(index))
          .flatMap(_.remove(LargeBeneficiaryAddressPage(index)))
          .flatMap(_.remove(LargeBeneficiaryAddressInternationalPage(index)))
      case _           => super.cleanup(value, userAnswers)
    }

}
