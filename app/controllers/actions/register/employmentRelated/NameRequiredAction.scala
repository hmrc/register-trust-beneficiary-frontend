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

package controllers.actions.register.employmentRelated

import controllers.actions
import controllers.actions.BeneficiaryNameRequest
import models.requests.RegistrationDataRequest
import pages.register.beneficiaries.companyoremploymentrelated.employmentRelated.LargeBeneficiaryNamePage
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.ActionTransformer

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class NameRequiredActionAction(
  index: Int,
  override protected val executionContext: ExecutionContext,
  override val messagesApi: MessagesApi
) extends ActionTransformer[RegistrationDataRequest, BeneficiaryNameRequest] with I18nSupport {

  override protected def transform[A](request: RegistrationDataRequest[A]): Future[BeneficiaryNameRequest[A]] =
    Future.successful(actions.BeneficiaryNameRequest[A](request, getName(request)))

  private def getName[A](request: RegistrationDataRequest[A]): String =
    request.userAnswers.get(LargeBeneficiaryNamePage(index)) match {
      case Some(name) => name
      case _          => request.messages(using messagesApi)("employmentRelatedBeneficiary.name.default")
    }

}

class NameRequiredAction @Inject() (
  executionContext: ExecutionContext,
  messagesApi: MessagesApi
) {

  def apply(index: Int): NameRequiredActionAction =
    new NameRequiredActionAction(index, executionContext, messagesApi)

}
