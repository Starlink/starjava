#
#  Makefile to build the SPLAT JNI shared library.
#  Based on the standard SPLAT package makefile.

#  Defaults.
#  ========

#  Pathname of the root directory beneath which other Starlink software
#  is currently installed. Used to locate include files and static
#  libraries.

STARLINK = /star

#  Starlink include directory.

STAR_INC=$(STARLINK)/include

#  Starlink libraries directory.

STAR_LIB=$(STARLINK)/lib

#  Directory to put the shareable library. This is usually it's place
#  in the local distribution system.

TARGET_LIB = ../../lib

#  List of local shareable libraries that we need to resolve against.
#  Use a list that of search directories and library names like:
#    -L/standardplace -L/localplace1 -ljniast -L/localplace2 -ljnihds

JAVA_SHAREABLES = 

#  Default macros for compiling C source code.

CC = cc
CFLAGS = -O

#  Default for Fortran compiler, if used as part of the BLD_SHR macro.
FC = f77

#  Default file type extension for a shareable library and command for
#  building a shareable library (the default acts as a null command).

SHARE = .so
BLD_SHR = :

#  Java specific platform name (used for locating JNI include files).

JAVA_SYSTEM = unknown

#  Home for the Java development system needed to compile any JNI
#  code. Note this rule assumes this is installed in the Starlink
#  tree, this is unlikely as JDKs may not be distributed and this
#  place normally only contains a JRE. 

JAVA_HOME = $(STARLINK)/java/jdk

#  Include directories for the Java development system. Notes from
#  above also apply here (i.e. these directories will not exist on
#  most systems).

JAVA_INCLUDE = $(JAVA_HOME)/include

JAVA_SYSTEM_INCLUDE = $(JAVA_INCLUDE)/$(JAVA_SYSTEM)

.SUFFIXES:
.SUFFIXES: .o .c

.c.o:
	$(CC) $(CFLAGS) -c $<

#  Define source files.
#  ====================

#  Prefix for the package in lower-case as used in filenames etc.

PKG_NAME = splat

#  List of files comprising the required source.

SOURCE_FILES = $(LINK_SCRIPT) $(PRIVATE_INCLUDES) $(C_ROUTINES)

#  Link script.  This script does not form part of the package but is
#  required for building it.  It will not be installed.

LINK_SCRIPT = splat_libraries

#  List of private include files.  These are include files
#  which form part of the package and are required in order to build
#  it, but which are not required by users of it.

PRIVATE_INCLUDES = uk_ac_starlink_splat_imagedata_NDFJ.h \
                   NDFJImplGet.h

#  C routines required for building the shared library.

C_ROUTINES = NDFJImpl.c

#  List of files which must be built from the source files before the
#  package can be installed for use.  This should comprise all the files
#  that are required to use the package (but excluding the date stamp
#  file).

BUILT_FILES = $(SHAREABLE_LIBRARY)

#  List of object files produced by compiling the source code.

OBJECT_FILES = $(C_ROUTINES:.c=.o)

#  The shareable library file to be built and rules for building it.
#  The third argument to $(BLD_SHR) should provide the information
#  necessary to link any libraries called by this package. For SPLAT
#  we need to include all of NDF and its AST dependencies. These are
#  all expected to be in $(STAR_LIB) or $(ADDLIBS). See the
#  "splat_libraries" script for details.
#
#  How the libraries go in depends on LINK_MODE:
#
#     extract: the objects of every archive are extracted and all of
#        them are linked into the shareable library.
#
#     archive: the archives are given to the linker, which takes only
#        the members that are needed (the macOS linker searches the
#        archives repeatedly, so their order does not matter). Libraries that the installation has only as
#        shareable libraries are copied next to the shareable library,
#        given the install name that $(SET_SHR_ID) sets (its arguments
#        are the copy and its file name) and linked against.
#
#  In either mode, the licence of each library linked in, when there is
#  a <library>.LICENCE file (such as libhdf5.LICENCE) in this directory,
#  is copied next to the shareable library; <library> is the file name
#  without its version and extension (libgc.1.dylib and libgc.so.1 give
#  libgc).

LINK_MODE = extract
SET_SHR_ID = :

SHAREABLE_LIBRARY = $(TARGET_LIB)/lib$(PKG_NAME)$(SHARE)

$(SHAREABLE_LIBRARY): $(C_ROUTINES) $(OBJECT_FILES) $(LINK_SCRIPT)
	if test "$(LINK_MODE)" = "archive"; then \
	   archives="`./$(LINK_SCRIPT)`"; \
	   shareables=""; \
	   for f in `./$(LINK_SCRIPT) -shareable` ""; do \
	      if test -n "$$f"; then \
	         name="`basename $$f`"; \
	         echo "Bundling $$f"; \
	         rm -f $(TARGET_LIB)/$$name; \
	         cp $$f $(TARGET_LIB)/$$name; \
	         chmod u+w $(TARGET_LIB)/$$name; \
	         $(SET_SHR_ID) $(TARGET_LIB)/$$name $$name; \
	         shareables="$$shareables $(TARGET_LIB)/$$name"; \
	      fi; \
	   done; \
	   $(BLD_SHR) $@ '$(OBJECT_FILES) $(JAVA_SHAREABLES)' "$$archives $$shareables"; \
	   linked="$$archives $$shareables"; \
	else \
	   mkdir temp; \
	   (cd temp; \
	      for f in `../$(LINK_SCRIPT)` ""; do \
	         echo "Processing $$f"; \
	         if test -n "$$f"; then \
	            ar x $$f; \
	         fi;\
	   done); \
	   $(BLD_SHR) $@ '$(OBJECT_FILES) temp/*.o $(JAVA_SHAREABLES)' ''; \
	   rm -r -f temp; \
	   linked="`./$(LINK_SCRIPT)`"; \
	fi; \
	for f in $$linked ""; do \
	   if test -n "$$f"; then \
	      lib="`basename $$f | sed -E -e 's/[.-][0-9].*$$//' -e 's/\.(a|dylib|so)$$//'`"; \
	      if test -r $$lib.LICENCE; then \
	         echo "Copying $$lib.LICENCE"; \
	         rm -f $(TARGET_LIB)/$$lib.LICENCE; \
	         cp $$lib.LICENCE $(TARGET_LIB)/$$lib.LICENCE; \
	      fi; \
	   fi; \
	done

#  star/mem.h (included by f77.h) includes <gc.h> when Starlink was
#  configured with libgc, but an installation may not ship gc.h. mem.h
#  uses gc.h only for GC_INIT, which starMemInit calls; this library
#  never calls starMemInit, so garbage collection is never enabled and
#  an empty gc.h in the build directory (found through -I.) serves when
#  $(STAR_INC) has none. The stamp file records that this was done, so
#  that the object is not rebuilt on every run when gc.h is installed.

gc_h.stamp:
	if test ! -r $(STAR_INC)/gc.h; then touch gc.h; fi
	touch gc_h.stamp

#  build: build the shareable library.

build: $(BUILT_FILES)

#  clean: clean up the source directory.

clean:
	@- rm -f $(OBJECT_FILES) gc.h gc_h.stamp

#  unbuild: perform a clean and also remove the shareable library

unbuild: clean
	@- rm -f $(SHAREABLE_LIBRARY)

#  Include file dependencies.

NDFJImpl.o: uk_ac_starlink_splat_imagedata_NDFJ.h NDFJImplGet.h gc_h.stamp
