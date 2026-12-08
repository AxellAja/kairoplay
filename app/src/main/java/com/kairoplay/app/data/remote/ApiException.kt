package com.kairoplay.app.data.remote

/** Server membalas, tetapi isinya tidak bisa dipakai (mis. data kosong atau ada error GraphQL). */
class ApiException(message: String) : Exception(message)
