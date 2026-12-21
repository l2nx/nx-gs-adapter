plugins {
    id("l2-protocol.conventions")
}

description = "Html dialogs of the Lineage 2 client: how it reads a page, numbers its clicks and fills their inputs"

dependencies {
    api(libs.jspecify)
    api(libs.jsoup)
}
