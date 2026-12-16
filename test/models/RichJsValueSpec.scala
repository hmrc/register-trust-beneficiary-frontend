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

package models

import base.SpecBase
import play.api.libs.json.*

class RichJsValueSpec extends SpecBase {

  "RichJsValue.set" must {

    "return an error when the path is empty" in {

      val json: JsValue = Json.obj()

      json.set(JsPath, JsString("value")).isError mustBe true
    }

    "return an error for a recursive search path" in {

      val json: JsValue = Json.obj()

      json
        .set(
          JsPath \\ "name",
          JsString("value")
        )
        .isError mustBe true
    }

    "set a new key on a JSON object" in {

      val json: JsValue = Json.obj()

      json.set(
        JsPath \ "name",
        JsString("value")
      ) mustBe JsSuccess(
        Json.obj("name" -> "value")
      )
    }

    "update an existing key" in {

      val json: JsValue = Json.obj("name" -> "old")

      json.set(
        JsPath \ "name",
        JsString("new")
      ) mustBe JsSuccess(
        Json.obj("name" -> "new")
      )
    }

    "return an error when setting a key on a non-object value" in {

      val json: JsValue = JsString("existing")

      json
        .set(
          JsPath \ "name",
          JsString("value")
        )
        .isError mustBe true
    }

    "append an element to a JSON array" in {

      val json: JsValue = Json.arr("first")

      json.set(
        JsPath \ 1,
        JsString("second")
      ) mustBe JsSuccess(
        Json.arr("first", "second")
      )
    }

    "update an existing array element" in {

      val json: JsValue = Json.arr("first", "second")

      json.set(
        JsPath \ 0,
        JsString("updated")
      ) mustBe JsSuccess(
        Json.arr("updated", "second")
      )
    }

    "return an error when the array index is negative" in {

      val json: JsValue = Json.arr("first")

      json
        .set(
          JsPath \ -1,
          JsString("value")
        )
        .isError mustBe true
    }

    "return an error when the array index exceeds the array size" in {

      val json: JsValue = Json.arr("first")

      json
        .set(
          JsPath \ 3,
          JsString("value")
        )
        .isError mustBe true
    }

    "return an error when setting an index on a non-array value" in {

      val json: JsValue = Json.obj()

      json
        .set(
          JsPath \ 0,
          JsString("value")
        )
        .isError mustBe true
    }

    "create a missing nested JSON object" in {

      val json: JsValue = Json.obj()

      json.set(
        JsPath \ "parent" \ "child",
        JsString("value")
      ) mustBe JsSuccess(
        Json.obj(
          "parent" -> Json.obj("child" -> "value")
        )
      )
    }

    "create a missing nested JSON array" in {

      val json: JsValue = Json.obj()

      json.set(
        JsPath \ "items" \ 0,
        JsString("value")
      ) mustBe JsSuccess(
        Json.obj("items" -> Json.arr("value"))
      )
    }

    "update an existing nested JSON object" in {

      val json: JsValue = Json.obj(
        "parent" -> Json.obj("child" -> "old")
      )

      json.set(
        JsPath \ "parent" \ "child",
        JsString("new")
      ) mustBe JsSuccess(
        Json.obj(
          "parent" -> Json.obj("child" -> "new")
        )
      )
    }

    "return an error when creating a nested recursive search" in {

      val json: JsValue = Json.obj()

      json
        .set(
          (JsPath \ "parent") \\ "child",
          JsString("value")
        )
        .isError mustBe true
    }
  }

  "RichJsValue.remove" must {

    "return an error when the path is empty" in {

      val json: JsValue = Json.obj()

      json.remove(JsPath).isError mustBe true
    }

    "remove an existing key" in {

      val json: JsValue = Json.obj(
        "name" -> "value",
        "age"  -> 20
      )

      json.remove(
        JsPath \ "name"
      ) mustBe JsSuccess(
        Json.obj("age" -> 20)
      )
    }

    "return an error when the key does not exist" in {

      val json: JsValue = Json.obj()

      json
        .remove(
          JsPath \ "missing"
        )
        .isError mustBe true
    }

    "return an error when removing a key from a non-object value" in {

      val json: JsValue = JsString("value")

      json
        .remove(
          JsPath \ "name"
        )
        .isError mustBe true
    }

    "remove an existing array element" in {

      val json: JsValue = Json.arr("first", "second", "third")

      json.remove(
        JsPath \ 1
      ) mustBe JsSuccess(
        Json.arr("first", "third")
      )
    }

    "return an error when removing a negative array index" in {

      val json: JsValue = Json.arr("first")

      json
        .remove(
          JsPath \ -1
        )
        .isError mustBe true
    }

    "return an error when removing an index equal to the array size" in {

      val json: JsValue = Json.arr("first")

      json
        .remove(
          JsPath \ 1
        )
        .isError mustBe true
    }

    "remove a nested object key" in {

      val json: JsValue = Json.obj(
        "parent" -> Json.obj(
          "child" -> "value",
          "other" -> "retained"
        )
      )

      json.remove(
        JsPath \ "parent" \ "child"
      ) mustBe JsSuccess(
        Json.obj(
          "parent" -> Json.obj("other" -> "retained")
        )
      )
    }

    "remove a nested array element" in {

      val json: JsValue = Json.obj(
        "items" -> Json.arr("first", "second")
      )

      json.remove(
        JsPath \ "items" \ 0
      ) mustBe JsSuccess(
        Json.obj("items" -> Json.arr("second"))
      )
    }

    "return an error when the parent object does not exist" in {

      val json: JsValue = Json.obj()

      json
        .remove(
          JsPath \ "parent" \ "child"
        )
        .isError mustBe true
    }

    "return an error when the parent array does not exist" in {

      val json: JsValue = Json.obj()

      json
        .remove(
          JsPath \ "items" \ 0
        )
        .isError mustBe true
    }

    "return an error when removing a missing nested recursive path" in {

      val json: JsValue = Json.obj()

      json
        .remove(
          (JsPath \ "parent") \\ "child"
        )
        .isError mustBe true
    }
  }

  "RichJsObject" must {

    "successfully set an object value" in {

      Json
        .obj()
        .setObject(
          JsPath \ "name",
          JsString("value")
        ) mustBe JsSuccess(
        Json.obj("name" -> "value")
      )
    }

    "return an error when setting an invalid object path" in {

      Json
        .obj()
        .setObject(
          JsPath,
          JsString("value")
        )
        .isError mustBe true
    }

    "successfully remove an object value" in {

      Json
        .obj("name" -> "value")
        .removeObject(
          JsPath \ "name"
        ) mustBe JsSuccess(Json.obj())
    }

    "return an error when removing a missing object value" in {

      Json
        .obj()
        .removeObject(
          JsPath \ "missing"
        )
        .isError mustBe true
    }
  }

}
