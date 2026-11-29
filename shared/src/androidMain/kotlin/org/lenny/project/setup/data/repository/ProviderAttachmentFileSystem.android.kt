package org.lenny.project.setup.data.repository

import okio.FileSystem

internal actual fun providerAttachmentFileSystem(): FileSystem = FileSystem.SYSTEM
