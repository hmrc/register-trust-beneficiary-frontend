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

package models.core.pages

import base.SpecBase
import play.api.libs.json.*

class AddressSpec extends SpecBase {

  private val ukAddress = UKAddress(
    line1 = "10 High Street",
    line2 = "Slough",
    line3 = None,
    line4 = None,
    postcode = "SL1 1AA"
  )

  private val internationalAddress = InternationalAddress(
    line1 = "10 Main Street",
    line2 = "Mumbai",
    line3 = None,
    country = "IN"
  )

  "Address reads" must {

    "deserialize a UK address" in {

      val json = Json.toJson(ukAddress)

      json.validate[Address].get mustBe ukAddress
    }

    "deserialize an international address" in {

      val json = Json.toJson(internationalAddress)

      json.validate[Address].get mustBe internationalAddress
    }

    "return an error for invalid address JSON" in {

      Json
        .obj(
          "line1" -> "10 High Street"
        )
        .validate[Address]
        .isError mustBe true
    }

    "return an error for empty JSON" in {

      Json.obj().validate[Address].isError mustBe true
    }

    "prefer a UK address when both postcode and country are present" in {

      val json = Json.obj(
        "line1"    -> "10 High Street",
        "line2"    -> "Slough",
        "postcode" -> "SL1 1AA",
        "country"  -> "GB"
      )

      assert(
        json.validate[Address].get.isInstanceOf[UKAddress]
      )
    }
  }

  "Address writes" must {

    "serialize a UK address" in {

      val address: Address = ukAddress

      Json.toJson(address) mustBe Json.obj(
        "line1"    -> "10 High Street",
        "line2"    -> "Slough",
        "postcode" -> "SL1 1AA"
      )
    }

    "serialize an international address" in {

      val address: Address = internationalAddress

      Json.toJson(address) mustBe Json.obj(
        "line1"   -> "10 Main Street",
        "line2"   -> "Mumbai",
        "country" -> "IN"
      )
    }

    "serialize optional UK address lines" in {

      val address: Address = ukAddress.copy(
        line3 = Some("Berkshire"),
        line4 = Some("England")
      )

      val json = Json.toJson(address)

      (json \ "line3").as[String] mustBe "Berkshire"
      (json \ "line4").as[String] mustBe "England"
    }

    "serialize an optional international address line" in {

      val address: Address = internationalAddress.copy(
        line3 = Some("Maharashtra")
      )

      val json = Json.toJson(address)

      (json \ "line3").as[String] mustBe "Maharashtra"
    }
  }

}
