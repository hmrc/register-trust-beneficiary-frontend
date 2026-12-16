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

package pages.register.beneficiaries.charityortrust.trust

import errors.TrustErrors
import models.UserAnswers
import pages.QuestionPage
import play.api.libs.json.JsPath
import sections.beneficiaries.{Beneficiaries, TrustBeneficiaries}

final case class AddressUKYesNoPage(index: Int) extends QuestionPage[Boolean] {

  override def path: JsPath = JsPath \ Beneficiaries.toString \ TrustBeneficiaries.toString \ index \ toString

  override def toString: String = "addressUKYesNo"

  override def cleanup(value: Option[Boolean], userAnswers: UserAnswers): Either[TrustErrors, UserAnswers] =
    value match {
      case Some(true)  =>
        userAnswers.remove(AddressInternationalPage(index))
      case Some(false) =>
        userAnswers.remove(AddressUKPage(index))
      case None        =>
        super.cleanup(value, userAnswers)
    }

}
