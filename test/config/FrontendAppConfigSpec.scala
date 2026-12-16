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

package config

import base.SpecBase
import play.api.i18n.{Lang, MessagesImpl}

class FrontendAppConfigSpec extends SpecBase {

  val config: FrontendAppConfig = injector.instanceOf[FrontendAppConfig]

  "FrontendAppConfig" when {

    ".helplineUrl" when {
      "in English mode" must {
        "return trusts helpline URL" in {
          val messages = MessagesImpl(Lang("en"), messagesApi)

          config.helplineUrl(using
            messages
          ) mustBe "https://www.gov.uk/government/organisations/hm-revenue-customs/contact/trusts"
        }
      }

      "in Welsh mode" must {
        "return Welsh language helpline URL" in {
          val messages = MessagesImpl(Lang("cy"), messagesApi)

          config.helplineUrl(using
            messages
          ) mustBe "https://www.gov.uk/government/organisations/hm-revenue-customs/contact/welsh-language-helplines"
        }
      }
    }

    "expose login, continue, logout URLs and logoutAudit" in {
      config.loginUrl         mustBe "http://localhost:9949/auth-login-stub/gg-sign-in"
      config.loginContinueUrl mustBe "http://localhost:9781/trusts-registration"
      config.logoutUrl        mustBe "/gg/sign-out"
      config.logoutAudit      mustBe false
    }

    ".feedbackUrl" must {
      "return the expected feedbackFrontendUrl with useServiceNavigation parameter" in {
        config.feedbackFrontendUrl mustBe "http://localhost:9514/feedback/trusts?useServiceNavigation"
      }
    }

    ".timeOutUrl" must {
      "return the expected timeOut URL" in {
        config.timeOutUrl mustBe "http://localhost:8837/trusts-registration/beneficiaries/this-service-has-been-reset"
      }
    }
  }

}
